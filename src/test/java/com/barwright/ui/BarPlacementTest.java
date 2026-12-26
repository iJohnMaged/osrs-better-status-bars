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
import com.barwright.options.BarDirection;
import com.barwright.options.IconPosition;
import com.barwright.vitals.BarType;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneLiteConfig;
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
	private final DragKey dragKey = mock(DragKey.class);
	private final BarOverlay hp = bar(BarType.HITPOINTS);
	private final BarOverlay prayer = bar(BarType.PRAYER);

	private BarOverlay bar(BarType type)
	{
		return new BarOverlay(type, client, null, null, store, null, dragKey);
	}

	@Before
	public void before()
	{
		when(client.getRealDimensions()).thenReturn(new Dimension(1000, 800));
		placement.setBars(Arrays.asList(hp, prayer));
	}

	@Test
	public void defaultBarsFitEveryStartingLayoutAboveTheChatbox()
	{
		Rectangle smallResizable = new Rectangle(0, 0, 765, 503);
		for (Arrangement arrangement : Arrangement.values())
		{
			check(arrangement, slots(config()), FIXED_MODE, FIXED_MODE.y + FIXED_MODE.height);
			check(arrangement, slots(config()), smallResizable, 503 - 165);
			check(arrangement, slots(config()), new Rectangle(0, 0, 1920, 1080), 1080 - 165);

			BarwrightConfig upright = config();
			when(upright.hpDirection()).thenReturn(BarDirection.UP);
			when(upright.prayerDirection()).thenReturn(BarDirection.UP);
			when(upright.runDirection()).thenReturn(BarDirection.UP);
			when(upright.specDirection()).thenReturn(BarDirection.UP);
			if (arrangement != Arrangement.STACKED)
			{
				check(arrangement, slots(upright), FIXED_MODE, FIXED_MODE.y + FIXED_MODE.height);
				check(arrangement, slots(upright), smallResizable, 503 - 165);
			}
		}
	}

	@Test
	public void chatboxIsOnlyInTheWayInResizableMode()
	{
		when(client.getRealDimensions()).thenReturn(new Dimension(765, 503));
		placement.placeBars();
		int fixed = hp.getBounds().y;
		when(client.isResized()).thenReturn(true);
		placement.placeBars();
		assertTrue(hp.getBounds().y < fixed);
	}

	private static Map<BarType, BarPlacement.Slot> slots(BarwrightConfig config)
	{
		Appearance look = Fixtures.appearance(config);
		Map<BarType, BarPlacement.Slot> slots = new EnumMap<>(BarType.class);
		for (BarType type : BarType.values())
		{
			BarLayout layout = look.bar(type).layout;
			slots.put(type, new BarPlacement.Slot(layout.size, layout.bar));
		}
		return slots;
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

	private static void check(Arrangement arrangement, Map<BarType, BarPlacement.Slot> slots, Rectangle area, int bottom)
	{
		Rectangle allowed = new Rectangle(area.x, area.y, area.width, bottom - area.y);
		Map<BarType, Point> places = BarPlacement.arrange(arrangement, slots, 6, area, bottom);
		assertEquals(slots.keySet(), places.keySet());
		for (BarType a : places.keySet())
		{
			Rectangle ra = new Rectangle(places.get(a), slots.get(a).size);
			assertTrue(arrangement + " " + a + " " + ra + " in " + allowed, allowed.contains(ra));
			for (BarType b : places.keySet())
			{
				assertFalse(arrangement + " " + a + " " + b, a != b && ra.intersects(new Rectangle(places.get(b), slots.get(b).size)));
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

	/** What RuneLite does for one mouse move while an edge is dragged. */
	private static void drag(BarOverlay bar, Rectangle managed, int leftBy, int topBy, int rightBy, int bottomBy)
	{
		Point before = managed.getLocation();
		int right = managed.x + managed.width + rightBy;
		int bottom = managed.y + managed.height + bottomBy;
		int min = bar.getMinimumSize();
		managed.x = leftBy == 0 ? managed.x : Math.min(managed.x + leftBy, right - min);
		managed.y = topBy == 0 ? managed.y : Math.min(managed.y + topBy, bottom - min);
		managed.setSize(Math.max(min, right - managed.x), Math.max(min, bottom - managed.y));
		bar.setPreferredSize(managed.getSize());
		Point location = bar.getPreferredLocation();
		if (location != null)
		{
			location.translate(managed.x - before.x, managed.y - before.y);
		}
	}

	private Rectangle startDrag(Point location)
	{
		when(dragKey.isHeld()).thenReturn(true);
		hp.setPreferredLocation(location);
		placement.placeBars();
		Dimension size = store.get().bar(BarType.HITPOINTS).layout.size;
		return new Rectangle(location == null ? hp.getBounds().getLocation() : location, size);
	}

	@Test
	public void neverMovedBarKeepsItsOtherEdgeAndItsPlace()
	{
		Rectangle managed = startDrag(null);
		Rectangle start = new Rectangle(managed);
		drag(hp, managed, -10, 0, 0, 0);
		placement.placeBars();
		drag(hp, managed, -20, 0, 0, 0);
		assertEquals(start.x - 30, hp.getPreferredLocation().x);
		assertEquals(start.y, hp.getPreferredLocation().y);

		placement.finishDrags();
		verify(configManager).setConfiguration(BarwrightConfig.GROUP, "hpLength", (Object) 210);
		assertEquals("does not go back to the middle", start.x - 30, hp.getPreferredLocation().x);

		// 1000 x 800 window: the bar is in the middle across, in the lower half down
		int width = start.width + 30;
		assertTrue(Math.abs(start.x - 30 + width / 2 - 500) < 50);
		verify(configManager).setConfiguration("runelite", hp.getName() + "_originX", "CENTER");
		verify(configManager).setConfiguration("runelite", hp.getName() + "_originY", "BOTTOM");
		verify(configManager).setConfiguration("runelite", hp.getName() + "_preferredLocation",
			(Object) new Point(start.x - 30 - 500, start.y - 800));
		verify(overlayManager).remove(hp);
		verify(overlayManager).add(hp);
	}

	@Test
	public void leftAndTopEdgesStopWithTheBar()
	{
		when(config.hpIcon()).thenReturn(IconPosition.BEFORE);
		Appearance outsideIcon = Fixtures.appearance(config);
		when(store.get()).thenReturn(outsideIcon);
		Rectangle managed = startDrag(new Point(300, 300));
		Rectangle start = new Rectangle(managed);
		for (int i = 0; i < 30; i++)
		{
			drag(hp, managed, 10, 1, 0, 0);
		}
		assertEquals("RuneLite went to its own minimum", new Dimension(8, 8), managed.getSize());
		placement.finishDrags();

		// 20 long and 3 thick, but the icon and its gap stay
		verify(configManager).setConfiguration(BarwrightConfig.GROUP, "hpLength", (Object) 20);
		int icon = 12;
		assertEquals("right edge stayed", start.x + start.width - (20 + icon + BarLayout.GAP), hp.getPreferredLocation().x);
		assertTrue("bottom edge stayed", hp.getPreferredLocation().y > start.y);
		verify(overlayManager, never()).remove(hp);
	}

	@Test
	public void rightEdgeNeverMovesTheBar()
	{
		Rectangle managed = startDrag(new Point(300, 300));
		drag(hp, managed, 0, 0, -500, 0);
		drag(hp, managed, 0, 0, 0, 0);
		placement.finishDrags();
		assertEquals(new Point(300, 300), hp.getPreferredLocation());
	}

	@Test
	public void sizeSurvivesLettingGoOfTheKeyFirst() throws Exception
	{
		DragKey key = new DragKey(mock(RuneLiteConfig.class));
		key.setOnRelease(placement::finishDrags);
		Rectangle managed = startDrag(new Point(300, 300));
		drag(hp, managed, 0, 0, 40, 0);
		SwingUtilities.invokeAndWait(key::hotkeyReleased);
		SwingUtilities.invokeAndWait(() ->
		{
		});
		verify(configManager).setConfiguration(BarwrightConfig.GROUP, "hpLength", (Object) 220);
		assertNull(hp.getPreferredSize());
		verify(overlayManager).saveOverlay(hp);
	}

	@Test
	public void uprightBarGetsThickerFromTheFirstPixelDespiteWideText()
	{
		BarwrightConfig upright = config();
		when(upright.prayerDirection()).thenReturn(BarDirection.UP);
		BarLayout layout = Fixtures.appearance(upright).bar(BarType.PRAYER).layout;
		assertTrue("text is wider than the bar", layout.size.width > layout.bar.width);
		Dimension wider = new Dimension(layout.size.width + 5, layout.size.height);
		assertEquals(25, layout.resized(wider, Fixtures.appearance(upright).bar(BarType.PRAYER).settings).height);
	}

	@Test
	public void resetWorksWhileThePluginIsOff()
	{
		placement.setBars(Collections.emptyList());
		placement.resetPositions();
		for (BarType type : BarType.values())
		{
			verify(configManager).unsetConfiguration("runelite", BarOverlay.nameOf(type) + "_preferredLocation");
		}
		verify(overlayManager, never()).resetOverlay(any());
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
