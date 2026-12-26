package com.barwright.ui;

import com.barwright.BarwrightConfig;
import com.barwright.theme.BarStyle;
import com.barwright.theme.CornerShape;
import com.barwright.theme.FillStyle;
import com.barwright.theme.FrameStyle;
import com.barwright.vitals.Condition;
import com.barwright.vitals.PrayerTime;
import com.barwright.vitals.Vital;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import org.mockito.Mockito;

final class Fixtures
{
	static final BarStyle STYLE = BarStyle.builder()
		.fill(FillStyle.values()[1])
		.frame(FrameStyle.values()[1])
		.shape(CornerShape.values()[1])
		.color(new Color(200, 40, 40))
		.accent(new Color(240, 90, 90))
		.background(new Color(20, 20, 20, 200))
		.frameColor(Color.BLACK)
		.frameAccent(Color.GRAY)
		.textColor(Color.WHITE)
		.textOutline(Color.BLACK)
		.animated(true)
		.build();

	private Fixtures()
	{
	}

	/** All defaults; stub single settings on it. */
	static BarwrightConfig config()
	{
		return Mockito.mock(BarwrightConfig.class, Mockito.CALLS_REAL_METHODS);
	}

	static Appearance appearance(BarwrightConfig config)
	{
		return new Appearance(config, (theme, type) -> STYLE);
	}

	static AppearanceStore store(BarwrightConfig config)
	{
		AppearanceStore store = Mockito.mock(AppearanceStore.class);
		// Reads the mocked settings, so not inside when()
		Appearance appearance = appearance(config);
		Mockito.when(store.get()).thenReturn(appearance);
		Mockito.doAnswer(i ->
		{
			((Runnable) i.getArgument(0)).run();
			return null;
		}).when(store).batch(Mockito.any());
		return store;
	}

	static Vital vital(int current, int max)
	{
		return new Vital(current, max, (double) current / max, false, Condition.NONE, -1);
	}

	static PrayerTime time(long millis, boolean exact)
	{
		return new PrayerTime(true, millis, (int) (millis / 600), exact);
	}

	static BufferedImage canvas()
	{
		return new BufferedImage(400, 300, BufferedImage.TYPE_INT_ARGB);
	}

	static boolean hasInk(BufferedImage image)
	{
		return Arrays.stream(pixels(image)).anyMatch(argb -> argb >>> 24 != 0);
	}

	static boolean samePixels(BufferedImage a, BufferedImage b)
	{
		return Arrays.equals(pixels(a), pixels(b));
	}

	private static int[] pixels(BufferedImage image)
	{
		return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
	}
}
