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
}
