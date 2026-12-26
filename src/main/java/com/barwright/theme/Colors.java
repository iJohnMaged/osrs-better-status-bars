package com.barwright.theme;

import java.awt.Color;

/** Colour arithmetic. Alpha is kept unless a method says otherwise. */
final class Colors
{
	private Colors()
	{
	}

	/** Moves a towards b; keeps the alpha of a. */
	static Color mix(Color a, Color b, double t)
	{
		return new Color(
			channel(a.getRed(), b.getRed(), t),
			channel(a.getGreen(), b.getGreen(), t),
			channel(a.getBlue(), b.getBlue(), t),
			a.getAlpha());
	}

	static Color light(Color c, double t)
	{
		return mix(c, Color.WHITE, t);
	}

	static Color dark(Color c, double t)
	{
		return mix(c, Color.BLACK, t);
	}

	/** Multiplies the alpha. */
	static Color fade(Color c, double t)
	{
		return new Color(c.getRed(), c.getGreen(), c.getBlue(), clamp(c.getAlpha() * t));
	}

	/** WCAG contrast ratio of two colours, ignoring alpha. */
	static double contrast(Color a, Color b)
	{
		double la = luminance(a);
		double lb = luminance(b);
		return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
	}

	private static double luminance(Color c)
	{
		return 0.2126 * linear(c.getRed()) + 0.7152 * linear(c.getGreen()) + 0.0722 * linear(c.getBlue());
	}

	private static double linear(int channel)
	{
		double v = channel / 255.0;
		return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
	}

	private static int channel(int a, int b, double t)
	{
		return clamp(a + (b - a) * t);
	}

	private static int clamp(double v)
	{
		return (int) Math.round(Math.max(0, Math.min(255, v)));
	}
}
