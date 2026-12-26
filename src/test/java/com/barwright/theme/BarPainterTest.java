package com.barwright.theme;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import com.barwright.options.BarDirection;
import com.barwright.vitals.BarType;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import org.junit.Test;

public class BarPainterTest
{
	private static final int PAD = 12;
	private static final int[][] SIZES = {{40, 3}, {40, 6}, {180, 20}, {90, 35}, {600, 60}};

	/** The bar on a transparent picture with room around it. */
	private static int[] render(BarPainter painter, BarStyle style, BarModel model, BarDirection direction, int w, int h)
	{
		BufferedImage image = new BufferedImage(w + 2 * PAD, h + 2 * PAD, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		g.translate(PAD, PAD);
		painter.paint(g, style, model, direction, w, h);
		g.dispose();
		return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
	}

	private static BarModel everything(double value, long now)
	{
		return ContactSheet.model(value).preview(Math.min(1, value + 0.2)).previewDelayed(Math.min(1, value + 0.3))
			.wasted(0.1).regen(0.5).warning(0.7).nowMillis(now).build();
	}

	private static BarModel plain(double value)
	{
		return ContactSheet.model(value).build();
	}

	private static boolean paintedOutside(int[] pixels, int w, int h)
	{
		int stride = w + 2 * PAD;
		for (int i = 0; i < pixels.length; i++)
		{
			int x = i % stride - PAD;
			int y = i / stride - PAD;
			if (pixels[i] != 0 && (x < 0 || y < 0 || x >= w || y >= h))
			{
				return true;
			}
		}
		return false;
	}

	@Test
	public void everyThemePaintsInsideItsBoundsInEveryDirectionAndSize()
	{
		for (Theme theme : Theme.values())
		{
			for (BarType type : BarType.values())
			{
				for (BarDirection direction : BarDirection.values())
				{
					for (int[] size : SIZES)
					{
						int w = direction.isHorizontal() ? size[0] : size[1];
						int h = direction.isHorizontal() ? size[1] : size[0];
						String what = theme + " " + type + " " + direction + " " + w + "x" + h;
						BarPainter painter = new BarPainter();
						assertFalse(what, paintedOutside(render(painter, theme.style(type), everything(0.5, 5000), direction, w, h), w, h));
						int[] empty = render(painter, theme.style(type), plain(0), direction, w, h);
						int[] full = render(painter, theme.style(type), plain(1), direction, w, h);
						assertFalse(what, Arrays.equals(empty, full));
					}
				}
			}
		}
	}

	@Test
	public void everyCombinationOfPartsPaintsInside()
	{
		BarStyle base = Theme.CLEAN_FLAT.style(BarType.PRAYER);
		for (FillStyle fill : FillStyle.values())
		{
			for (FrameStyle frame : FrameStyle.values())
			{
				for (CornerShape shape : CornerShape.values())
				{
					BarStyle style = base.toBuilder().fill(fill).frame(frame).shape(shape).build();
					int[] pixels = render(new BarPainter(), style, everything(0.4, 1), BarDirection.UP, 18, 70);
					assertFalse(fill + " " + frame + " " + shape, paintedOutside(pixels, 18, 70));
				}
			}
		}
	}

	@Test
	public void tinySizesDoNotFail()
	{
		for (Theme theme : Theme.values())
		{
			for (int size = 0; size < 12; size++)
			{
				render(new BarPainter(), theme.style(BarType.HITPOINTS), everything(0.5, 1), BarDirection.RIGHT, size, size);
				render(new BarPainter(), theme.style(BarType.HITPOINTS), everything(0.5, 1), BarDirection.LEFT, 1, size);
			}
		}
	}

	@Test
	public void fillStaysInsideTheOutline()
	{
		// An opaque green fill in a frameless pointed bar must leave the corners empty
		BarStyle style = Theme.CLEAN_FLAT.style(BarType.HITPOINTS).toBuilder().shape(CornerShape.POINTED).build();
		int[] pixels = render(new BarPainter(), style, everything(1, 0), BarDirection.RIGHT, 100, 30);
		int stride = 100 + 2 * PAD;
		for (int[] corner : new int[][]{{0, 0}, {99, 0}, {0, 29}, {99, 29}, {3, 3}})
		{
			assertEquals(0, pixels[(corner[1] + PAD) * stride + corner[0] + PAD]);
		}
	}

	@Test
	public void fillCoversTheRightShareFromTheRightEnd()
	{
		BarStyle style = Theme.CLEAN_FLAT.style(BarType.HITPOINTS);
		int color = style.getColor().getRGB();
		assertSpan(style, color, BarDirection.RIGHT, 0, 25);
		assertSpan(style, color, BarDirection.LEFT, 75, 100);
		assertSpan(style, color, BarDirection.DOWN, 0, 25);
		assertSpan(style, color, BarDirection.UP, 75, 100);
		assertSpan(style, color, BarDirection.HORIZONTAL_CENTRE, 37, 62);
		assertSpan(style, color, BarDirection.VERTICAL_CENTRE, 37, 62);
	}

	private static void assertSpan(BarStyle style, int color, BarDirection direction, int from, int to)
	{
		boolean horizontal = direction.isHorizontal();
		int w = horizontal ? 100 : 10;
		int h = horizontal ? 10 : 100;
		int[] pixels = render(new BarPainter(), style, plain(0.25), direction, w, h);
		for (int at = 0; at < 100; at++)
		{
			int x = PAD + (horizontal ? at : 5);
			int y = PAD + (horizontal ? 5 : at);
			assertEquals(direction + " at " + at, at >= from && at < to, pixels[y * (w + 2 * PAD) + x] == color);
		}
	}

	@Test
	public void nearlyEmptyAndNearlyFullStayTellable()
	{
		BarStyle style = Theme.CLEAN_FLAT.style(BarType.HITPOINTS);
		BarPainter painter = new BarPainter();
		assertFalse(Arrays.equals(
			render(painter, style, plain(0), BarDirection.RIGHT, 100, 10),
			render(painter, style, plain(0.001), BarDirection.RIGHT, 100, 10)));
		assertFalse(Arrays.equals(
			render(painter, style, plain(1), BarDirection.RIGHT, 100, 10),
			render(painter, style, plain(0.999), BarDirection.RIGHT, 100, 10)));
	}

	@Test
	public void previewShowsOnEveryTheme()
	{
		for (Theme theme : Theme.values())
		{
			for (BarDirection direction : new BarDirection[]{BarDirection.RIGHT, BarDirection.VERTICAL_CENTRE})
			{
				int w = direction.isHorizontal() ? 200 : 24;
				int h = direction.isHorizontal() ? 24 : 200;
				BarPainter painter = new BarPainter();
				BarStyle style = theme.style(BarType.PRAYER);
				int[] before = render(painter, style, plain(0.5), direction, w, h);
				int[] gain = render(painter, style, ContactSheet.model(0.5).preview(0.7).previewDelayed(0.7).build(), direction, w, h);
				int[] loss = render(painter, style, ContactSheet.model(0.5).preview(0.3).previewDelayed(0.3).build(), direction, w, h);
				int[] later = render(painter, style, ContactSheet.model(0.5).preview(0.7).previewDelayed(0.9).build(), direction, w, h);
				int[] waste = render(painter, style, ContactSheet.model(0.5).wasted(0.1).build(), direction, w, h);
				assertTrue(theme + " gain", visible(before, gain) > 60);
				assertTrue(theme + " loss", visible(before, loss) > 60);
				assertTrue(theme + " later", visible(gain, later) > 60);
				assertTrue(theme + " waste", visible(before, waste) > 25);
			}
		}
	}

	/** Pixels that changed enough to notice. */
	private static int visible(int[] a, int[] b)
	{
		int n = 0;
		for (int i = 0; i < a.length; i++)
		{
			n += difference(a[i], b[i]) > 40 ? 1 : 0;
		}
		return n;
	}

	private static int difference(int a, int b)
	{
		int sum = 0;
		for (int shift = 0; shift < 32; shift += 8)
		{
			sum += Math.abs((a >> shift & 255) - (b >> shift & 255));
		}
		return sum;
	}

	@Test
	public void cacheFollowsStyleSizeAndDirection()
	{
		BarPainter reused = new BarPainter();
		BarStyle gilded = Theme.GILDED_ALTAR.style(BarType.HITPOINTS);
		BarStyle hearts = Theme.HEART_ROW.style(BarType.HITPOINTS);
		Object[][] steps = {
			{gilded, BarDirection.RIGHT, 120, 20}, {gilded, BarDirection.LEFT, 120, 20}, {gilded, BarDirection.LEFT, 130, 20},
			{hearts, BarDirection.LEFT, 130, 20}, {hearts, BarDirection.LEFT, 130, 26},
			{hearts.toBuilder().color(Color.PINK).build(), BarDirection.LEFT, 130, 26}, {gilded, BarDirection.RIGHT, 120, 20}};
		for (Object[] s : steps)
		{
			BarStyle style = (BarStyle) s[0];
			BarDirection direction = (BarDirection) s[1];
			int w = (int) s[2];
			int h = (int) s[3];
			assertArrayEquals(
				render(new BarPainter(), style, everything(0.6, 9), direction, w, h),
				render(reused, style, everything(0.6, 9), direction, w, h));
		}
	}

	@Test
	public void animationsMoveOnlyWhenAllowed()
	{
		BarStyle moving = Theme.POTION_VIAL.style(BarType.RUN_ENERGY);
		BarStyle still = moving.toBuilder().animated(false).build();
		BarPainter painter = new BarPainter();
		BarModel early = ContactSheet.model(0.8).nowMillis(0).build();
		BarModel late = ContactSheet.model(0.8).nowMillis(700).build();
		assertFalse(Arrays.equals(
			render(painter, moving, early, BarDirection.RIGHT, 200, 24), render(painter, moving, late, BarDirection.RIGHT, 200, 24)));
		assertArrayEquals(
			render(painter, still, early, BarDirection.RIGHT, 200, 24), render(painter, still, late, BarDirection.RIGHT, 200, 24));
	}

	@Test
	public void graphicsAreLeftAsTheyWere()
	{
		BufferedImage image = new BufferedImage(200, 40, BufferedImage.TYPE_INT_ARGB);
		for (Theme theme : Theme.values())
		{
			Graphics2D g = image.createGraphics();
			Composite half = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f);
			g.setComposite(half);
			g.setClip(new Rectangle(0, 0, 180, 40));
			new BarPainter().paint(g, theme.style(BarType.HITPOINTS), everything(0.5, 1), BarDirection.RIGHT, 180, 24);
			assertEquals(half, g.getComposite());
			assertEquals(new Rectangle(0, 0, 180, 40), g.getClip().getBounds());
			assertTrue(g.getTransform().isIdentity());
			g.dispose();
		}
	}

	@Test
	public void opacityAppliesToTheWholeBar()
	{
		for (Theme theme : Theme.values())
		{
			BufferedImage image = new BufferedImage(180, 24, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = image.createGraphics();
			g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0f));
			new BarPainter().paint(g, theme.style(BarType.HITPOINTS), everything(0.5, 1), BarDirection.RIGHT, 180, 24);
			g.dispose();
			for (int pixel : image.getRGB(0, 0, 180, 24, null, 0, 180))
			{
				assertEquals(theme.toString(), 0, pixel >>> 24);
			}
		}
	}

	@Test
	public void fillAreaLeavesRoomForTheFrame()
	{
		BarStyle battery = Theme.BATTERY_CELLS.style(BarType.HITPOINTS);
		int inset = battery.getFrame().inset(20);
		assertTrue(inset > 0);
		Rectangle right = BarPainter.fillArea(battery, BarDirection.RIGHT, 100, 20);
		Rectangle left = BarPainter.fillArea(battery, BarDirection.LEFT, 100, 20);
		assertEquals(inset, right.x);
		assertTrue("the terminal is at the full end", left.x > inset);
		assertEquals(right.width, left.width);
		assertEquals(new Rectangle(0, 0, 100, 20),
			BarPainter.fillArea(Theme.CLEAN_FLAT.style(BarType.HITPOINTS), BarDirection.RIGHT, 100, 20));
		assertNotNull(BarPainter.fillArea(battery, BarDirection.UP, 1, 1));
	}

	@Test
	public void themesLookDifferentFromEachOther()
	{
		Theme[] themes = Theme.values();
		int[][] renders = new int[themes.length][];
		for (int i = 1; i < themes.length; i++)
		{
			renders[i] = render(new BarPainter(), themes[i].style(BarType.HITPOINTS), plain(0.6), BarDirection.RIGHT, 180, 24);
		}
		for (int a = 1; a < themes.length; a++)
		{
			for (int b = a + 1; b < themes.length; b++)
			{
				int changed = visible(renders[a], renders[b]);
				assertTrue(themes[a] + " and " + themes[b] + ": " + changed, changed > 180 * 24 / 4);
			}
		}
	}
}
