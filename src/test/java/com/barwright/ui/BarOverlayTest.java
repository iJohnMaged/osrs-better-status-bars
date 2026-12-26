package com.barwright.ui;

import static com.barwright.ui.Fixtures.canvas;
import static com.barwright.ui.Fixtures.config;
import static com.barwright.ui.Fixtures.hasInk;
import static com.barwright.ui.Fixtures.samePixels;
import static com.barwright.ui.Fixtures.store;
import static com.barwright.ui.Fixtures.time;
import static com.barwright.ui.Fixtures.vital;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.barwright.BarwrightConfig;
import com.barwright.options.BarDirection;
import com.barwright.options.ShowWhen;
import com.barwright.options.TextPosition;
import com.barwright.options.TimePosition;
import com.barwright.vitals.BarType;
import com.barwright.vitals.HoverPreview;
import com.barwright.vitals.PrayerTime;
import com.barwright.vitals.Preview;
import com.barwright.vitals.VitalsTracker;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import org.junit.Before;
import org.junit.Test;

public class BarOverlayTest
{
	private final BarwrightConfig config = config();
	private final Client client = mock(Client.class);
	private final VitalsTracker tracker = mock(VitalsTracker.class);
	private final HoverPreview hover = mock(HoverPreview.class);
	private final SpriteCache sprites = mock(SpriteCache.class);
	private final DragKey dragKey = mock(DragKey.class);
	private final BufferedImage image = canvas();
	private final Graphics2D g = image.createGraphics();

	@Before
	public void before()
	{
		when(tracker.get(any())).thenReturn(vital(45, 99));
		when(tracker.prayerTime()).thenReturn(time(83_400, false));
		when(tracker.prayerTimeAt(anyInt())).thenReturn(time(310_000, false));
	}

	private BarOverlay overlay(BarType type)
	{
		return new BarOverlay(type, client, tracker, hover, store(config), sprites, dragKey);
	}

	@Test
	public void savedPositionKeysAreUnique()
	{
		Set<String> names = new HashSet<>();
		for (BarType type : BarType.values())
		{
			names.add(overlay(type).getName());
		}
		assertEquals(BarType.values().length, names.size());
		assertTrue("RuneLite rejects keys with a colon", names.stream().noneMatch(n -> n.contains(":")));
	}

	@Test
	public void drawsEveryBarInEveryOrientation()
	{
		for (BarDirection direction : BarDirection.values())
		{
			when(config.prayerDirection()).thenReturn(direction);
			for (TextPosition text : TextPosition.values())
			{
				when(config.prayerTextPosition()).thenReturn(text);
				for (TimePosition time : TimePosition.values())
				{
					when(config.timePosition()).thenReturn(time);
					BufferedImage canvas = canvas();
					assertNotNull(overlay(BarType.PRAYER).render(canvas.createGraphics(), 1000));
					assertTrue(hasInk(canvas));
				}
			}
		}
	}

	@Test
	public void sizeDoesNotChangeWithTheNumbers()
	{
		BarOverlay overlay = overlay(BarType.PRAYER);
		Dimension size = new Dimension(overlay.render(g, 1000));
		when(tracker.get(any())).thenReturn(vital(115, 99));
		when(tracker.prayerTime()).thenReturn(PrayerTime.NOT_DRAINING);
		assertEquals(size, overlay.render(g, 1016));
	}

	@Test
	public void hiddenBarsShowWhileMovingOverlays()
	{
		when(config.hpShowWhen()).thenReturn(ShowWhen.LOW);
		BarOverlay overlay = overlay(BarType.HITPOINTS);
		assertNull(overlay.render(g, 1000));
		when(dragKey.isHeld()).thenReturn(true);
		assertNotNull(overlay.render(g, 1016));
	}

	@Test
	public void switchedOffBarsNeverShow()
	{
		when(config.hpShow()).thenReturn(false);
		when(dragKey.isHeld()).thenReturn(true);
		assertNull(overlay(BarType.HITPOINTS).render(g, 1000));
	}

	@Test
	public void littlePrayerTimeCountsAsLow()
	{
		when(config.prayerShowWhen()).thenReturn(ShowWhen.LOW);
		assertNull(overlay(BarType.PRAYER).render(g, 1000));
		when(tracker.prayerTime()).thenReturn(time(15_000, true));
		assertNotNull(overlay(BarType.PRAYER).render(g, 1000));
		when(config.timeWarning()).thenReturn(0);
		assertNull(overlay(BarType.PRAYER).render(g, 1000));
	}

	@Test
	public void hidesWhileBanking()
	{
		when(config.hideWhileBanking()).thenReturn(true);
		BarOverlay overlay = overlay(BarType.HITPOINTS);
		assertNotNull(overlay.render(g, 1000));
		Widget bank = mock(Widget.class);
		when(client.getWidget(InterfaceID.Bankmain.UNIVERSE)).thenReturn(bank);
		assertNull(overlay.render(g, 1016));
		when(bank.isHidden()).thenReturn(true);
		assertNotNull(overlay.render(g, 1032));
	}

	@Test
	public void previewAddsTheAmount()
	{
		BufferedImage before = canvas();
		overlay(BarType.HITPOINTS).render(before.createGraphics(), 1000);
		when(hover.get(BarType.HITPOINTS)).thenReturn(new Preview(65, 65, 0, false));
		overlay(BarType.HITPOINTS).render(g, 1000);
		assertFalse(samePixels(image, before));

		when(config.previewEnabled()).thenReturn(false);
		BufferedImage off = canvas();
		overlay(BarType.HITPOINTS).render(off.createGraphics(), 1000);
		assertTrue(samePixels(before, off));
	}

	@Test
	public void prayerPotionPreviewsTimeAtTheNewPoints()
	{
		overlay(BarType.PRAYER).render(g, 1000);
		verify(tracker, never()).prayerTimeAt(anyInt());
		when(hover.get(BarType.PRAYER)).thenReturn(new Preview(76, 76, 0, false));
		overlay(BarType.PRAYER).render(g, 1000);
		verify(tracker).prayerTimeAt(76);
	}

	@Test
	public void followsTheEdgeWhileResizing()
	{
		BarOverlay overlay = overlay(BarType.HITPOINTS);
		Dimension size = overlay.render(g, 1000);
		Dimension wider = new Dimension(size.width + 40, size.height);
		overlay.setPreferredSize(wider);
		assertEquals(wider, overlay.render(g, 1016));
		assertEquals("same result on the next frame", wider, overlay.render(g, 1032));
	}
}
