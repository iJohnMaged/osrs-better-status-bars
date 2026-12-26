package com.barwright.theme;

import static com.barwright.theme.Colors.fade;
import static com.barwright.theme.Colors.light;
import java.awt.Color;
import java.awt.Graphics2D;

/** Small moving details drawn over the cached fill every frame, so they stay few and cheap. */
enum Motion
{
	NONE,
	/** Bubbles rising from the bottom of the screen side. */
	BUBBLES,
	/** Cracks that swell and dim. */
	EMBERS,
	/** Slow puffs. */
	DRIFT,
	/** Stars that blink. */
	TWINKLE,
	/** A bright spot running along. */
	PULSE,
	/** A line wiping across. */
	SWEEP;

	private static final int SHADES = 16;
	private static final int MOST_PUFFS = 40;

	/** Colours from invisible to full, made once per style. */
	Color[] shades(BarStyle style)
	{
		Color top;
		switch (this)
		{
			case EMBERS:
				top = fade(style.getColor(), 0.2);
				break;
			case DRIFT:
				top = fade(light(style.getAccent(), 0.35), 0.16);
				break;
			case BUBBLES:
				top = fade(light(style.getColor(), 0.75), 0.8);
				break;
			default:
				top = fade(light(style.getColor(), 0.85), 0.8);
		}
		Color[] shades = new Color[SHADES];
		for (int i = 0; i < SHADES; i++)
		{
			shades[i] = fade(top, (double) i / (SHADES - 1));
		}
		return shades;
	}

	/**
	 * Paints in the fill's own space (see {@link Canvas}).
	 *
	 * @param rise which way is up on screen: 0 is towards y = 0, 1 towards larger x, -1 towards smaller x
	 */
	void paint(Graphics2D g, Color[] shades, int length, int thickness, int rise, long now)
	{
		switch (this)
		{
			case BUBBLES:
				bubbles(g, shades, length, thickness, rise, now);
				break;
			case EMBERS:
				for (int i = 0, x = 0; x < length; i++, x += Math.max(5, thickness))
				{
					int r = thickness / 3 + i * 7 % Math.max(1, thickness / 3);
					blob(g, shade(shades, wave(now, 2600, i * 0.37)), x, thickness * (30 + i * 29 % 45) / 100, r);
				}
				break;
			case DRIFT:
				int span = length + 2 * thickness;
				int step = Math.max(thickness, length * 2 / MOST_PUFFS + 1);
				for (int i = 0; i * step < length * 2; i++)
				{
					double x = (i * step * 0.61 + now / 1000.0 * (4 + i % 3 * 3)) % span - thickness;
					g.setColor(shade(shades, 0.4 + 0.6 * wave(now, 5000, i * 0.29)));
					g.fillOval((int) x, thickness * (i * 31 % 70 - 10) / 100, thickness + i * 5 % thickness, thickness * 2 / 3);
				}
				break;
			case TWINKLE:
				for (int i = 0, x = thickness / 2; x < length; i++, x += Math.max(6, thickness * 2 / 3))
				{
					double glow = wave(now, 1900 + i % 5 * 370, i * 0.43);
					int y = thickness * (18 + i * 37 % 64) / 100;
					g.setColor(shade(shades, glow * glow * glow));
					g.fillRect(x - 1, y, 3, 1);
					g.fillRect(x, y - 1, 1, 3);
				}
				break;
			case PULSE:
				double at = now % 2800 / 2800.0 * (length * 1.3) - length * 0.15;
				int tail = Math.max(6, thickness);
				for (int i = 0; i < 8; i++)
				{
					g.setColor(shade(shades, (8 - i) / 11.0));
					g.fillRect((int) at - tail * i / 8, thickness * 2 / 5, Math.max(1, tail / 8), Math.max(1, thickness / 5));
				}
				break;
			case SWEEP:
				int y = (int) (now % 2200 / 2200.0 * (thickness + 6)) - 3;
				g.setColor(shades[6]);
				g.fillRect(0, y - 1, length, 3);
				g.setColor(shades[11]);
				g.fillRect(0, y, length, 1);
				break;
			default:
		}
	}

	private static void bubbles(Graphics2D g, Color[] shades, int length, int thickness, int rise, long now)
	{
		int n = Math.max(2, length / Math.max(6, thickness));
		for (int i = 0; i < n; i++)
		{
			double t = (now / (2200.0 + i % 4 * 500) + i * 0.377) % 1;
			int r = Math.max(1, thickness * (4 + i % 3 * 2) / 100);
			int x;
			int y;
			if (rise == 0)
			{
				x = (int) ((i * 0.618 % 1) * length);
				y = (int) (thickness * (1 - t * 0.85));
			}
			else
			{
				x = (int) ((rise > 0 ? t : 1 - t) * length);
				y = (int) (thickness * (0.15 + 0.7 * (i * 0.618 % 1)));
			}
			g.setColor(shade(shades, Math.min(1, 4 * Math.min(t, 1 - t))));
			g.drawOval(x - r, y - r, 2 * r, 2 * r);
		}
	}

	private static void blob(Graphics2D g, Color c, int x, int y, int r)
	{
		g.setColor(c);
		for (int i = 4; i > 0; i--)
		{
			int s = r * i / 4;
			g.fillOval(x - s, y - s, 2 * s, 2 * s);
		}
	}

	private static double wave(long now, int period, double phase)
	{
		return 0.5 + 0.5 * Math.sin((now % period / (double) period + phase) * 2 * Math.PI);
	}

	private static Color shade(Color[] shades, double strength)
	{
		return shades[(int) Math.round(Math.max(0, Math.min(1, strength)) * (SHADES - 1))];
	}
}
