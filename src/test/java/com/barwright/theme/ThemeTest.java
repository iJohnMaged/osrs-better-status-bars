package com.barwright.theme;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import com.barwright.vitals.BarType;
import java.awt.Color;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;

public class ThemeTest
{
	@Test
	public void labelsAreUnique()
	{
		Set<String> labels = new HashSet<>();
		for (Theme theme : Theme.values())
		{
			assertTrue(theme.toString(), labels.add(theme.toString()));
		}
	}

	@Test
	public void sameAsMainFallsBackToTheDefault()
	{
		assertEquals(Theme.CLEAN_FLAT.style(BarType.PRAYER), Theme.SAME_AS_MAIN.style(BarType.PRAYER));
	}

	@Test
	public void stylesNameRealPartsNotTheSettingPlaceholder()
	{
		for (Theme theme : Theme.values())
		{
			for (BarType type : BarType.values())
			{
				BarStyle style = theme.style(type);
				assertNotEquals(FillStyle.THEME, style.getFill());
				assertNotEquals(FrameStyle.THEME, style.getFrame());
				assertNotEquals(CornerShape.THEME, style.getShape());
			}
		}
	}

	@Test
	public void textStandsOutFromItsOutline()
	{
		for (Theme theme : Theme.values())
		{
			BarStyle style = theme.style(BarType.HITPOINTS);
			double contrast = Colors.contrast(style.getTextColor(), style.getTextOutline());
			assertTrue(theme + ": " + contrast, contrast >= 7);
			assertEquals(255, style.getTextColor().getAlpha());
		}
	}

	@Test
	public void barsOfOneThemeAreTellableApart()
	{
		for (Theme theme : Theme.values())
		{
			for (BarType a : BarType.values())
			{
				for (BarType b : BarType.values())
				{
					if (a.ordinal() < b.ordinal())
					{
						double distance = distance(theme.style(a).getColor(), theme.style(b).getColor());
						assertTrue(theme + " " + a + " " + b + ": " + distance, distance >= 40);
					}
				}
			}
		}
	}

	@Test
	public void everyPartIsUsedByATheme()
	{
		Set<Object> used = new HashSet<>();
		for (Theme theme : Theme.values())
		{
			for (BarType type : BarType.values())
			{
				BarStyle style = theme.style(type);
				used.add(style.getFill());
				used.add(style.getFrame());
				used.add(style.getShape());
			}
		}
		assertEquals(FillStyle.values().length + FrameStyle.values().length + CornerShape.values().length - 3, used.size());
	}

	private static double distance(Color a, Color b)
	{
		return Math.sqrt(Math.pow(a.getRed() - b.getRed(), 2) + Math.pow(a.getGreen() - b.getGreen(), 2)
			+ Math.pow(a.getBlue() - b.getBlue(), 2));
	}

	/** Machado et al.: how reds and greens merge without green, or without red, receptors. */
	private static final double[][][] SIGHT = {
		{{0.367322, 0.860646, -0.227968}, {0.280085, 0.672501, 0.047413}, {-0.011820, 0.042940, 0.968881}},
		{{0.152286, 1.052583, -0.204868}, {0.114503, 0.786281, 0.099216}, {-0.003882, -0.048116, 1.051998}}};

	@Test
	public void barsStayTellableApartForColourBlindPlayers()
	{
		int[][] pairs = {{0, 3}, {2, 3}, {0, 2}, {1, 3}};
		for (Theme theme : Theme.values())
		{
			for (int[] pair : pairs)
			{
				for (double[][] sight : SIGHT)
				{
					double[] a = seen(theme.style(BarType.values()[pair[0]]), sight);
					double[] b = seen(theme.style(BarType.values()[pair[1]]), sight);
					double distance = Math.sqrt(Math.pow(a[0] - b[0], 2) + Math.pow(a[1] - b[1], 2) + Math.pow(a[2] - b[2], 2));
					assertTrue(theme + " " + BarType.values()[pair[0]] + " " + BarType.values()[pair[1]] + ": " + distance, distance >= 15);
				}
			}
		}
	}

	/** The bar's overall colour in CIELAB, as seen. */
	private static double[] seen(BarStyle style, double[][] sight)
	{
		double[] main = linear(style.getColor());
		double[] accent = linear(style.getAccent());
		double[] rgb = new double[3];
		for (int i = 0; i < 3; i++)
		{
			for (int k = 0; k < 3; k++)
			{
				rgb[i] += sight[i][k] * (0.65 * main[k] + 0.35 * accent[k]);
			}
			rgb[i] = Math.max(0, Math.min(1, rgb[i]));
		}
		double x = lab((0.4124 * rgb[0] + 0.3576 * rgb[1] + 0.1805 * rgb[2]) / 0.9505);
		double y = lab(0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2]);
		double z = lab((0.0193 * rgb[0] + 0.1192 * rgb[1] + 0.9505 * rgb[2]) / 1.089);
		return new double[]{116 * y - 16, 500 * (x - y), 200 * (y - z)};
	}

	private static double lab(double t)
	{
		return t > 0.008856 ? Math.cbrt(t) : 7.787 * t + 16 / 116.0;
	}

	private static double[] linear(Color c)
	{
		double[] out = new double[3];
		int[] in = {c.getRed(), c.getGreen(), c.getBlue()};
		for (int i = 0; i < 3; i++)
		{
			double v = in[i] / 255.0;
			out[i] = v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
		}
		return out;
	}
}
