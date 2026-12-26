package com.barwright.access;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import com.barwright.BarwrightConfig;
import com.barwright.options.Arrangement;
import com.barwright.options.BarDirection;
import com.barwright.options.IconPosition;
import com.barwright.options.ShowWhen;
import com.barwright.options.TextMode;
import com.barwright.options.TextPosition;
import com.barwright.options.TimeFormat;
import com.barwright.options.TimePosition;
import com.barwright.theme.CornerShape;
import com.barwright.theme.FillStyle;
import com.barwright.theme.FrameStyle;
import com.barwright.theme.Theme;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;
import org.junit.Test;

/**
 * RuneLite reads settings through a proxy that lives outside this plugin's package. This test
 * sits in another package on purpose: it only compiles while every setting type is public.
 */
public class ConfigAccessTest
{
	private final BarwrightConfig config = new BarwrightConfig()
	{
	};

	@Test
	public void settingsAreReadableFromOutsideThePackage()
	{
		Theme theme = config.theme();
		FillStyle fill = config.fill();
		FrameStyle frame = config.frame();
		CornerShape shape = config.shape();
		Arrangement arrangement = config.arrangement();
		BarDirection direction = config.hpDirection();
		ShowWhen showWhen = config.hpShowWhen();
		TextMode text = config.hpText();
		TextPosition textPosition = config.hpTextPosition();
		IconPosition icon = config.hpIcon();
		TimePosition timePosition = config.timePosition();
		TimeFormat timeFormat = config.timeFormat();
		for (Object value : new Object[]{theme, fill, frame, shape, arrangement, direction, showWhen, text, textPosition, icon, timePosition, timeFormat, config.font()})
		{
			assertNotNull(value);
		}
	}

	@Test
	public void startsWithJustHitpointsAndPrayerAndPlainNumbers()
	{
		assertTrue(config.hpShow());
		assertTrue(config.prayerShow());
		assertFalse(config.runShow());
		assertFalse(config.specShow());
		assertEquals(TextMode.CURRENT, config.hpText());
		assertEquals(TextMode.CURRENT, config.prayerText());
		assertEquals(TextMode.CURRENT, config.runText());
		assertEquals(TextMode.CURRENT, config.specText());
		assertFalse(config.timeShow());
		assertFalse(config.warningEnabled());
	}

	@Test
	public void itemsAreConsistent() throws Exception
	{
		Set<String> keys = new HashSet<>();
		Set<Integer> positions = new HashSet<>();
		for (Method method : BarwrightConfig.class.getDeclaredMethods())
		{
			ConfigItem item = method.getAnnotation(ConfigItem.class);
			if (item == null)
			{
				continue;
			}
			assertEquals("key matches method", method.getName(), item.keyName());
			assertTrue(item.keyName(), keys.add(item.keyName()));
			assertTrue(item.keyName(), positions.add(item.position()));
			// Sections start at 1, so these sit above them all
			assertEquals(item.keyName(), item.section().isEmpty(), item.position() < 1);
			assertTrue(item.keyName(), item.description().endsWith("."));
			if (method.getReturnType() == int.class)
			{
				Range range = method.getAnnotation(Range.class);
				int value = (int) method.invoke(config);
				assertTrue(item.keyName(), range != null && value >= range.min() && value <= range.max());
			}
		}
	}
}
