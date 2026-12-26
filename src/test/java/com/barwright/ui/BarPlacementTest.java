package com.barwright.ui;

import static com.barwright.ui.Fixtures.config;
import static com.barwright.ui.Fixtures.store;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.barwright.BarwrightConfig;
import com.barwright.options.Arrangement;
import com.barwright.vitals.BarType;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.ui.overlay.OverlayManager;
import org.junit.Before;
import org.junit.Test;

public class BarPlacementTest
{
	private static final Rectangle FIXED_MODE = new Rectangle(4, 4, 512, 334);

	private final BarwrightConfig config = config();
	private final Client client = mock(Client.class);
	private final OverlayManager overlayManager = mock(OverlayManager.class);
	private final ConfigManager configManager = mock(ConfigManager.class);
	private final AppearanceStore store = store(config);
	private final BarPlacement placement = new BarPlacement(client, store, overlayManager, configManager);
	private final BarOverlay hp = bar(BarType.HITPOINTS);
	private final BarOverlay prayer = bar(BarType.PRAYER);

	private BarOverlay bar(BarType type)
	{
		return new BarOverlay(type, client, null, null, store, null, null);
	}

	@Before
	public void before()
	{
		when(client.getRealDimensions()).thenReturn(new Dimension(1000, 800));
		placement.setBars(Arrays.asList(hp, prayer));
	}

	@Test
	public void startingLayoutsFitFixedModeWithoutOverlap()
	{
		Map<BarType, BarPlacement.Slot> flat = new EnumMap<>(BarType.class);
		Map<BarType, BarPlacement.Slot> tall = new EnumMap<>(BarType.class);
		for (BarType type : BarType.values())
		{
			flat.put(type, slot(200, 20));
			tall.put(type, slot(20, 100));
		}
		check(Arrangement.STACKED, flat);
		check(Arrangement.SIDE_BY_SIDE, tall);
		check(Arrangement.AROUND_CHARACTER, tall);
	}

	private static BarPlacement.Slot slot(int width, int height)
	{
		return new BarPlacement.Slot(new Dimension(width, height), new Rectangle(0, 0, width, height));
	}

	@Test
	public void stackedBarsLineUpWhateverIsBesideThem()
	{
		placement.placeBars();
		assertEquals(barLeft(hp), barLeft(prayer));
		assertTrue("prayer time makes its overlay wider", store.get().bar(BarType.PRAYER).layout.size.width
			> store.get().bar(BarType.HITPOINTS).layout.size.width);
	}

	private int barLeft(BarOverlay overlay)
	{
		return overlay.getBounds().x + store.get().bar(overlay.getType()).layout.bar.x;
	}

	private static void check(Arrangement arrangement, Map<BarType, BarPlacement.Slot> sizes)
	{
		Map<BarType, Point> places = BarPlacement.arrange(arrangement, sizes, 6, FIXED_MODE);
		assertEquals(sizes.keySet(), places.keySet());
		for (BarType a : places.keySet())
		{
			Rectangle ra = new Rectangle(places.get(a), sizes.get(a).size);
			assertTrue(arrangement + " " + ra, FIXED_MODE.contains(ra));
			for (BarType b : places.keySet())
			{
				assertFalse(a != b && ra.intersects(new Rectangle(places.get(b), sizes.get(b).size)));
			}
		}
	}

	@Test
	public void draggedBarsAreLeftAloneAndKeepTheirSlot()
	{
		placement.placeBars();
		Point prayerPlace = prayer.getBounds().getLocation();
		assertTrue(prayerPlace.y > hp.getBounds().y);

		hp.setPreferredLocation(new Point(5, 5));
		hp.getBounds().setLocation(5, 5);
		placement.placeBars();
		assertEquals(new Point(5, 5), hp.getBounds().getLocation());
		assertEquals("others do not jump", prayerPlace, prayer.getBounds().getLocation());
	}

	@Test
	public void savedEdgeDragBecomesSettings()
	{
		Dimension size = store.get().bar(BarType.HITPOINTS).layout.size;
		hp.setPreferredSize(new Dimension(size.width + 40, size.height + 6));
		placement.onRuneLiteConfigChanged(event("runelite", hp.getName() + "_preferredSize", "1x1"));

		verify(configManager).setConfiguration(BarwrightConfig.GROUP, "hpLength", (Object) 220);
		verify(configManager).setConfiguration(BarwrightConfig.GROUP, "hpThickness", (Object) 26);
		assertNull("RuneLite's own copy is dropped", hp.getPreferredSize());
		verify(overlayManager).saveOverlay(hp);
	}

	@Test
	public void unrelatedEventsAreIgnored()
	{
		hp.setPreferredSize(new Dimension(300, 30));
		placement.onRuneLiteConfigChanged(event("runelite", hp.getName() + "_preferredSize", null));
		placement.onRuneLiteConfigChanged(event("runelite", "Other_preferredSize", "1x1"));
		placement.onRuneLiteConfigChanged(event("other", hp.getName() + "_preferredSize", "1x1"));
		verify(configManager, never()).setConfiguration(anyString(), anyString(), (Object) any());
		verify(overlayManager, never()).saveOverlay(any());
	}

	private static ConfigChanged event(String group, String key, String value)
	{
		ConfigChanged event = new ConfigChanged();
		event.setGroup(group);
		event.setKey(key);
		event.setNewValue(value);
		return event;
	}
}
