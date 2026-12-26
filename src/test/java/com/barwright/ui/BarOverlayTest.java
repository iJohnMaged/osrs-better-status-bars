package com.barwright.ui;

import static com.barwright.ui.Fixtures.canvas;
import static com.barwright.ui.Fixtures.config;
import static com.barwright.ui.Fixtures.hasInk;
import static com.barwright.ui.Fixtures.samePixels;
import static com.barwright.ui.Fixtures.store;
import static com.barwright.ui.Fixtures.time;
import static com.barwright.ui.Fixtures.vital;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.barwright.BarwrightConfig;
import com.barwright.options.BarDirection;
import com.barwright.options.ShowWhen;
import com.barwright.options.TextMode;
import com.barwright.options.TextPosition;
import com.barwright.options.TimePosition;
import com.barwright.vitals.BarType;
import com.barwright.vitals.HoverPreview;
import com.barwright.vitals.PrayerTime;
import com.barwright.vitals.Preview;
import com.barwright.vitals.VitalsTracker;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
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
		when(client.getCanvasWidth()).thenReturn(400);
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
	public void iconSitsRightBeforeTheNumber()
	{
		assertEquals("no room outside the bar", new Dimension(180, 20), overlay(BarType.HITPOINTS).render(g, 1000));

		Rectangle beside = iconArea(TextMode.CURRENT_AND_MAX, BarDirection.RIGHT);
		assertEquals("clear of the frame", 16, beside.height);
		assertTrue("left of the middle: " + beside, beside.x > 40 && beside.x + beside.width < 90);

		Rectangle alone = iconArea(TextMode.NONE, BarDirection.RIGHT);
		assertEquals("takes the number's place", 90, alone.getCenterX(), 1);

		Rectangle upright = iconArea(TextMode.CURRENT_AND_MAX, BarDirection.UP);
		assertEquals("above the number", 16, upright.height);
		assertTrue(upright.toString(), upright.y + upright.height <= 92);
	}

	private Rectangle iconArea(TextMode text, BarDirection direction)
	{
		BufferedImage icon = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D paint = icon.createGraphics();
		paint.setColor(Color.MAGENTA);
		paint.fillRect(0, 0, 16, 16);
		when(sprites.get(anyInt(), anyInt())).thenReturn(icon);
		when(config.hpText()).thenReturn(text);
		when(config.hpDirection()).thenReturn(direction);
		BufferedImage canvas = canvas();
		overlay(BarType.HITPOINTS).render(canvas.createGraphics(), 1000);
		Rectangle area = null;
		for (int y = 0; y < canvas.getHeight(); y++)
		{
			for (int x = 0; x < canvas.getWidth(); x++)
			{
				if (canvas.getRGB(x, y) == Color.MAGENTA.getRGB())
				{
					Rectangle pixel = new Rectangle(x, y, 1, 1);
					area = area == null ? pixel : area.union(pixel);
				}
			}
		}
		assertNotNull(area);
		return area;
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
	public void combatOnlyHidesOutsideCombat()
	{
		assertNotNull("off by default", overlay(BarType.HITPOINTS).render(g, 1000));
		when(config.combatOnly()).thenReturn(true);
		when(config.combatTimeout()).thenReturn(25);
		BarOverlay overlay = overlay(BarType.HITPOINTS);
		assertNull(overlay.render(g, 1000));
		when(tracker.foughtWithin(25)).thenReturn(true);
		assertNotNull(overlay.render(g, 1016));
		when(tracker.foughtWithin(25)).thenReturn(false);
		assertNull("no extra delay", overlay.render(g, 1032));
		when(dragKey.isHeld()).thenReturn(true);
		assertNotNull("can be moved", overlay.render(g, 1048));

		when(dragKey.isHeld()).thenReturn(false);
		when(tracker.foughtWithin(25)).thenReturn(true);
		when(config.hpShowWhen()).thenReturn(ShowWhen.LOW);
		assertNull("own rule still applies", overlay(BarType.HITPOINTS).render(g, 1064));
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
	public void previewShowsOnTheBarButLeavesTheNumberAlone()
	{
		BufferedImage before = canvas();
		overlay(BarType.HITPOINTS).render(before.createGraphics(), 1000);
		when(hover.get(BarType.HITPOINTS)).thenReturn(new Preview(65, 65));
		overlay(BarType.HITPOINTS).render(g, 1000);
		assertFalse(samePixels(image, before));
		int[] hovered = texts(overlay(BarType.HITPOINTS)).get("45 / 99");
		when(hover.get(BarType.HITPOINTS)).thenReturn(null);
		assertArrayEquals(texts(overlay(BarType.HITPOINTS)).get("45 / 99"), hovered);
		when(hover.get(BarType.HITPOINTS)).thenReturn(new Preview(65, 65));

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
		when(hover.get(BarType.PRAYER)).thenReturn(new Preview(76, 76));
		overlay(BarType.PRAYER).render(g, 1000);
		verify(tracker).prayerTimeAt(76);
	}

	/** Every text drawn, with where it starts and ends on screen. */
	private Map<String, int[]> texts(BarOverlay overlay)
	{
		Map<String, int[]> drawn = new HashMap<>();
		Graphics2D spy = mock(Graphics2D.class, delegatesTo(g));
		doAnswer(i ->
		{
			String text = i.getArgument(0);
			int x = overlay.getBounds().x + (int) i.getArgument(1);
			int[] ends = {x, x + g.getFontMetrics().stringWidth(text)};
			// Outline passes come first, so the text itself is what stays
			drawn.put(text, ends);
			return null;
		}).when(spy).drawString(anyString(), anyInt(), anyInt());
		overlay.render(spy, 1000);
		return drawn;
	}

	@Test
	public void outsideNumberAndTimeStayApartAndOnScreenDuringAPreview()
	{
		when(hover.get(BarType.PRAYER)).thenReturn(new Preview(59, 71));
		for (TextPosition side : new TextPosition[]{TextPosition.BEFORE, TextPosition.AFTER})
		{
			when(config.prayerTextPosition()).thenReturn(side);
			for (TimePosition time : new TimePosition[]{TimePosition.WITH_NUMBER, TimePosition.valueOf(side.name())})
			{
				when(config.timePosition()).thenReturn(time);
				int width = overlay(BarType.PRAYER).render(g, 1000).width;
				for (int x : new int[]{0, 40, 400 - width})
				{
					BarOverlay overlay = overlay(BarType.PRAYER);
					overlay.getBounds().setLocation(x, 0);
					Map<String, int[]> texts = texts(overlay);
					assertEquals(texts.keySet().toString(), 2, texts.size());
					int[] number = texts.get("45 / 99");
					int[] left = texts.get("~1:23 > 5:10");
					String name = side + " " + time + " at " + x + " " + Arrays.toString(number) + Arrays.toString(left);
					assertTrue(name, number[1] < left[0] || left[1] < number[0]);
					assertTrue(name, Math.min(number[0], left[0]) >= 0 && Math.max(number[1], left[1]) <= 400);
				}
			}
		}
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
