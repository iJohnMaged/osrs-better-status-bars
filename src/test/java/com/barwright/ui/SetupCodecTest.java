package com.barwright.ui;

import static com.barwright.ui.Fixtures.config;
import static com.barwright.ui.Fixtures.store;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import com.barwright.BarwrightConfig;
import com.barwright.theme.Theme;
import com.google.gson.Gson;
import java.awt.Color;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.ConfigDescriptor;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigItemDescriptor;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;
import org.junit.Before;
import org.junit.Test;

public class SetupCodecTest
{
	private final Map<String, String> stored = new HashMap<>();
	private final ConfigManager configManager = mock(ConfigManager.class);
	private final BarwrightConfig config = config();
	private final SetupCodec codec = new SetupCodec(new Gson(), configManager, config, store(config));

	@Before
	public void before()
	{
		List<ConfigItemDescriptor> items = new ArrayList<>();
		for (Method method : BarwrightConfig.class.getDeclaredMethods())
		{
			ConfigItem item = method.getAnnotation(ConfigItem.class);
			if (item != null)
			{
				items.add(new ConfigItemDescriptor(item, method.getGenericReturnType(), get(method, Range.class),
					get(method, Alpha.class), get(method, Units.class)));
			}
		}
		assertTrue(items.size() > 80);
		when(configManager.getConfigDescriptor(any())).thenReturn(new ConfigDescriptor(null, new ArrayList<>(), items));
		when(configManager.getConfiguration(eq(BarwrightConfig.GROUP), anyString())).thenAnswer(i -> stored.get((String) i.getArgument(1)));
		doAnswer(i -> stored.put(i.getArgument(1), i.getArgument(2)))
			.when(configManager).setConfiguration(eq(BarwrightConfig.GROUP), anyString(), anyString());
		doAnswer(i -> stored.remove((String) i.getArgument(1)))
			.when(configManager).unsetConfiguration(eq(BarwrightConfig.GROUP), anyString());
	}

	private static <A extends Annotation> A get(Method method, Class<A> type)
	{
		return method.getAnnotation(type);
	}

	@Test
	public void pasteRestoresACopy() throws Exception
	{
		stored.put("theme", Theme.values()[1].name());
		stored.put("hpLength", "240");
		stored.put("overheadOffsetX", "-40");
		stored.put("gainColor", Integer.toString(new Color(1, 2, 3, 4).getRGB()));
		stored.put("smoothing", "false");
		stored.put("font", "{\"family\":\"Arial\",\"size\":14,\"bold\":true,\"italic\":false}");
		Map<String, String> before = new HashMap<>(stored);
		String text = codec.copy();
		assertFalse("one line", text.contains("\n"));

		stored.clear();
		stored.put("hpThickness", "99");
		codec.paste("  " + text + "\n");
		assertEquals("exactly the copy; other settings go back to default", before, stored);
	}

	@Test
	public void badInputChangesNothingAndSaysWhy()
	{
		stored.put("hpLength", "240");
		Map<String, String> before = new HashMap<>(stored);
		String good = codec.copy();

		rejects(null);
		rejects("");
		rejects("hello");
		rejects(SetupCodec.PREFIX);
		rejects(SetupCodec.PREFIX + "%%%");
		rejects(good.substring(0, good.length() - 6));
		rejects(SetupCodec.encode("[1,2]"));
		rejects(SetupCodec.encode("null"));
		rejects(SetupCodec.encode("{}"));
		rejects(SetupCodec.encode("{\"hpLength\":\"250\",\"unknown\":\"1\"}"));
		rejects(SetupCodec.encode("{\"hpThickness\":\"25\",\"hpLength\":\"99999\"}"));
		rejects(SetupCodec.encode("{\"hpLength\":\"abc\"}"));
		rejects(SetupCodec.encode("{\"hpLength\":null}"));
		rejects(SetupCodec.encode("{\"theme\":\"NO_SUCH\"}"));
		rejects(SetupCodec.encode("{\"smoothing\":\"maybe\"}"));
		rejects(SetupCodec.encode("{\"gainColor\":\"red\"}"));
		rejects(SetupCodec.encode("{\"font\":\"{}\"}"));
		rejects(SetupCodec.encode("{\"font\":\"not json\"}"));
		rejects("a bomb", SetupCodec.encode("{\"theme\":\"" + "A".repeat(2_000_000) + "\"}"));
		assertEquals(before, stored);
	}

	@Test
	public void deepNestingIsRejectedWithoutOverflowingTheStack()
	{
		rejects("objects", SetupCodec.encode("{\"theme\":".repeat(5_000)));
		rejects("arrays", SetupCodec.encode("{\"theme\":" + "[".repeat(50_000)));
		rejects("in a font", SetupCodec.encode("{\"font\":\"{'x':" + "[".repeat(50_000) + "\"}"));
	}

	@Test
	public void mainThemeCannotFollowItself() throws Exception
	{
		codec.paste(SetupCodec.encode("{\"theme\":\"SAME_AS_MAIN\",\"hpTheme\":\"SAME_AS_MAIN\"}"));
		assertEquals(null, stored.get("theme"));
		assertEquals("SAME_AS_MAIN", stored.get("hpTheme"));
	}

	private void rejects(String text)
	{
		rejects(text, text);
	}

	private void rejects(String name, String text)
	{
		try
		{
			codec.paste(text);
			fail("accepted " + name);
		}
		catch (SetupCodec.InvalidSetupException e)
		{
			assertFalse(e.getMessage().isEmpty());
		}
	}
}
