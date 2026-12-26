package com.barwright.ui;

import static com.barwright.ui.Fixtures.appearance;
import static com.barwright.ui.Fixtures.canvas;
import static com.barwright.ui.Fixtures.config;
import static com.barwright.ui.Fixtures.hasInk;
import static com.barwright.ui.Fixtures.store;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import com.barwright.BarwrightConfig;
import com.barwright.vitals.VitalsTracker;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.Prayer;
import net.runelite.client.game.SpriteManager;
import org.junit.Before;
import org.junit.Test;

public class OverheadPrayerOverlayTest
{
	private final BarwrightConfig config = config();
	private final VitalsTracker tracker = mock(VitalsTracker.class);
	private final SpriteCache sprites = mock(SpriteCache.class);
	private final BufferedImage image = canvas();

	@Before
	public void before()
	{
		BufferedImage icon = new BufferedImage(24, 24, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = icon.createGraphics();
		g.setColor(Color.WHITE);
		g.fillRect(0, 0, 24, 24);
		g.dispose();
		when(sprites.get(anyInt(), anyInt())).thenReturn(icon);
		when(tracker.prayerTime()).thenReturn(Fixtures.time(60_000, true));
	}

	private void draw(List<Prayer> prayers)
	{
		new OverheadPrayerOverlay(mock(Client.class), tracker, store(config), sprites)
			.draw(image.createGraphics(), appearance(config), prayers, 200, 200);
	}

	@Test
	public void everyPrayerHasItsOwnIcon()
	{
		Set<Integer> seen = new HashSet<>();
		for (Prayer prayer : Prayer.values())
		{
			assertNotEquals(prayer.name(), -1, PrayerSprites.of(prayer));
			assertTrue(prayer.name(), seen.add(PrayerSprites.of(prayer)));
		}
	}

	@Test
	public void rowsWrapAndSitAboveTheHead()
	{
		when(config.overheadPerRow()).thenReturn(2);
		draw(Arrays.asList(Prayer.PIETY, Prayer.PRESERVE, Prayer.RAPID_HEAL));
		// Two rows of 24 with a gap of 2: 150..174 and 176..200
		assertNotEquals("first row", 0, image.getRGB(180, 160) >>> 24);
		assertNotEquals("second row is centred", 0, image.getRGB(200, 190) >>> 24);
		assertEquals("only one in the second row", 0, image.getRGB(180, 190) >>> 24);
		assertEquals(0, image.getRGB(200, 201) >>> 24);
	}

	@Test
	public void leavesOutPrayersTheGameShows()
	{
		draw(Collections.singletonList(Prayer.PROTECT_FROM_MELEE));
		assertFalse(hasInk(image));
		when(config.overheadHideNative()).thenReturn(false);
		draw(Collections.singletonList(Prayer.PROTECT_FROM_MELEE));
		assertTrue(hasInk(image));
	}

	@Test
	public void offAndLoggedOutDrawNothing()
	{
		Client client = mock(Client.class);
		when(config.overheadShow()).thenReturn(true);
		assertNull(new OverheadPrayerOverlay(client, tracker, store(config), sprites).render(image.createGraphics()));
		assertFalse(hasInk(image));
	}

	@Test
	public void iconsAreScaledOnceAndRetriedUntilLoaded()
	{
		SpriteManager manager = mock(SpriteManager.class);
		SpriteCache cache = new SpriteCache(manager);
		assertNull(cache.get(115, 24));
		when(manager.getSprite(115, 0)).thenReturn(new BufferedImage(30, 15, BufferedImage.TYPE_INT_ARGB));
		BufferedImage scaled = cache.get(115, 24);
		assertNotNull(scaled);
		assertEquals(24, scaled.getWidth());
		assertEquals(12, scaled.getHeight());
		assertEquals(60, cache.get(115, 60).getWidth());
		assertEquals(45, cache.get(115, 45).getWidth());
		assertTrue(scaled == cache.get(115, 24));
		cache.clear();
		assertFalse(scaled == cache.get(115, 24));
	}
}
