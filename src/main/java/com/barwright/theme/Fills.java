package com.barwright.theme;

import static com.barwright.theme.Canvas.limit;
import static com.barwright.theme.Colors.dark;
import static com.barwright.theme.Colors.fade;
import static com.barwright.theme.Colors.light;
import static com.barwright.theme.Colors.mix;
import java.awt.Color;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** The painters behind {@link FillStyle}. Each paints a completely full bar once, for caching. */
final class Fills
{
	private static final int[][] BAYER = {{0, 8, 2, 10}, {12, 4, 14, 6}, {3, 11, 1, 9}, {15, 7, 13, 5}};

	private Fills()
	{
	}

	static void flat(Canvas c)
	{
		c.flood(c.color);
	}

	static void gradient(Canvas c)
	{
		c.shade(c.color, c.accent, 0, c.thickness);
	}

	static void gloss(Canvas c)
	{
		c.shade(c.color, c.accent, 0, c.thickness);
		double h = c.thickness * 0.46;
		c.shade(fade(light(c.color, 0.85), 0.75), fade(light(c.color, 0.6), 0.28), 0, h);
		c.shade(fade(light(c.color, 0.5), 0), fade(light(c.color, 0.5), 0.55), c.thickness * 0.72, c.thickness * 0.28);
	}

	static void chiselled(Canvas c)
	{
		double t = c.thickness;
		c.flood(c.color);
		// Wedge marks, as pressed with a chisel
		double w = Math.max(5, t * 0.62);
		Color cut = dark(c.accent, 0.5);
		Color lip = fade(light(c.color, 0.55), 0.8);
		for (double x = w * 0.4; x < c.length; x += w * 1.15)
		{
			boolean down = c.random.nextInt(3) > 0;
			double y = t * c.between(0.22, 0.32);
			double h = t * c.between(0.42, 0.5);
			double b = w * 0.36;
			double[] wedge = down
				? new double[]{x, y, x + b * 1.7, y, x + b * 0.85, y + h}
				: new double[]{x, y + h * 0.15, x + h * 1.05, y + h * 0.5, x, y + h * 0.85};
			double[] shifted = wedge.clone();
			for (int i = 0; i < shifted.length; i++)
			{
				shifted[i] += 1;
			}
			c.polygon(lip, shifted);
			c.polygon(cut, wedge);
		}
		double e = limit(t * 0.14, 1, 4);
		c.rect(light(c.color, 0.42), 0, 0, c.length, e);
		c.rect(dark(c.accent, 0.4), 0, t - e, c.length, e);
	}

	/** Ten cells, or a multiple of ten on long thin bars. */
	private static int tenths(Canvas c, double aspect)
	{
		return 10 * (int) Math.max(1, Math.round(c.length / (10 * c.thickness * aspect)));
	}

	static void segments(Canvas c)
	{
		int n = tenths(c, 1.6);
		double cell = c.length / n;
		double gap = limit(cell * 0.18, 1, 4);
		double r = limit(c.thickness * 0.2, 0, 5);
		for (int i = 0; i < n; i++)
		{
			double x = i * cell + gap / 2;
			c.g.setColor(c.accent);
			c.g.fill(new RoundRectangle2D.Double(x, 0, cell - gap, c.thickness, r, r));
			c.g.setColor(c.color);
			c.g.fill(new RoundRectangle2D.Double(x, 0, cell - gap, c.thickness * 0.6, r, r));
		}
	}

	static void slantedSegments(Canvas c)
	{
		double s = c.thickness * 0.45;
		int n = (int) Math.max(5, Math.round(c.length / Math.max(5, c.thickness * 0.62)));
		double cell = (c.length + s) / n;
		double gap = limit(cell * 0.25, 1, 5);
		for (int i = 0; i < n; i++)
		{
			double x = i * cell;
			c.polygon(mix(c.color, c.accent, (double) i / (n - 1)),
				x, 0, x + cell - gap, 0, x + cell - gap - s, c.thickness, x - s, c.thickness);
		}
	}

	static void stripes(Canvas c)
	{
		c.flood(c.color);
		double w = Math.max(4, c.thickness * 0.55);
		for (double x = -c.thickness; x < c.length + c.thickness; x += 2 * w)
		{
			c.polygon(c.accent, x + c.thickness, 0, x + c.thickness + w, 0, x + w, c.thickness, x, c.thickness);
		}
	}

	static void hatched(Canvas c)
	{
		c.flood(fade(c.accent, 0.45));
		double step = limit(c.thickness * 0.2, 2.5, 6);
		for (double x = -c.thickness; x < c.length + c.thickness; x += step)
		{
			double wobble = c.between(-0.8, 0.8);
			c.line(fade(c.color, c.between(0.7, 1)), c.between(0.8, 1.7),
				x + c.thickness + wobble, 0, x - wobble, c.thickness);
		}
		c.line(c.color, 1.6, 0, 0.8, c.length, 0.8);
		c.line(c.color, 1.6, 0, c.thickness - 0.8, c.length, c.thickness - 0.8);
	}

	static void crosshatched(Canvas c)
	{
		c.flood(fade(c.color, 0.62));
		double step = limit(c.thickness * 0.32, 3, 9);
		for (double x = -c.thickness; x < c.length + c.thickness; x += step)
		{
			c.line(fade(c.accent, 0.7), 0.9, x + c.thickness, 0, x, c.thickness);
			c.line(fade(c.accent, 0.7), 0.9, x, 0, x + c.thickness, c.thickness);
		}
	}

	static void scales(Canvas c)
	{
		c.flood(dark(c.color, 0.6));
		double w = limit(c.thickness * 0.5, 5, 18);
		double row = w * 0.5;
		int rows = (int) Math.ceil(c.thickness / row) + 1;
		for (int y = rows; y >= -1; y--)
		{
			for (double x = (y & 1) == 0 ? -w : -w / 2; x < c.length + w; x += w)
			{
				double top = y * row - w * 0.5;
				Shape scale = new Ellipse2D.Double(x, top, w, w * 1.1);
				double far = limit(top / c.thickness, 0, 1);
				c.g.setColor(mix(c.color, c.accent, limit(far * 0.6 + c.between(0, 0.3), 0, 1)));
				c.g.fill(scale);
				c.stroke(dark(c.color, 0.6), 1, scale);
				c.stroke(fade(light(c.color, 0.6), 0.7), 0.9,
					new Arc2D.Double(x + 1.5, top + 1.5, w - 3, w * 1.1 - 3, 215, 80, Arc2D.OPEN));
			}
		}
	}

	static void facets(Canvas c)
	{
		c.flood(c.color);
		double step = Math.max(5, c.thickness * 0.8);
		double x = -step;
		double bend = c.thickness * 0.5;
		while (x < c.length + step)
		{
			double next = x + step * c.between(0.7, 1.3);
			double mid = (x + next) / 2;
			double nextBend = c.thickness * c.between(0.25, 0.75);
			c.polygon(shard(c, 0.45), x, 0, next, 0, mid, bend);
			c.polygon(shard(c, 0.2), x, 0, mid, bend, x, c.thickness);
			c.polygon(shard(c, 0.05), next, 0, next, c.thickness, mid, bend);
			c.polygon(shard(c, -0.25), x, c.thickness, mid, bend, next, c.thickness);
			x = next;
			bend = nextBend;
		}
	}

	private static Color shard(Canvas c, double light)
	{
		Color base = mix(c.color, c.accent, c.random.nextDouble() * 0.8);
		double l = light + c.between(-0.12, 0.12);
		return l >= 0 ? light(base, l) : dark(base, -l);
	}

	/** One long step-cut stone. */
	static void gem(Canvas c)
	{
		double t = c.thickness;
		double e = t * 0.3;
		c.polygon(light(c.color, 0.5), 0, 0, c.length, 0, c.length - e, e, e, e);
		c.polygon(dark(c.accent, 0.35), 0, t, c.length, t, c.length - e, t - e, e, t - e);
		c.polygon(light(c.color, 0.25), 0, 0, e, e, e, t - e, 0, t);
		c.polygon(dark(c.accent, 0.15), c.length, 0, c.length - e, e, c.length - e, t - e, c.length, t);
		c.rect(c.color, e, e, c.length - 2 * e, t - 2 * e);
		// Light bouncing inside the table
		double step = t * 1.7;
		for (double x = e; x < c.length; x += step)
		{
			double w = step * c.between(0.25, 0.5);
			c.polygon(fade(light(c.color, 0.7), 0.5), x + e, e, x + e + w, e, x + w, t - e, x, t - e);
			c.polygon(fade(c.accent, 0.8), x + e + w, e, x + e + w * 1.6, e, x + w * 1.6, t - e, x + w, t - e);
		}
		c.line(fade(light(c.color, 0.8), 0.8), 0.8, e, e, c.length - e, e);
	}

	static void brushed(Canvas c)
	{
		double t = c.thickness;
		// A polished plate: a hard band of light, falling off to a dark edge with a thin return of light
		c.shade(dark(c.color, 0.15), light(c.color, 0.15), 0, t * 0.22);
		c.shade(light(c.color, 0.62), c.color, t * 0.22, t * 0.3);
		c.shade(c.color, dark(c.accent, 0.25), t * 0.52, t * 0.36);
		c.shade(c.accent, light(c.color, 0.2), t * 0.88, t * 0.12);
		for (double y = 0.5; y < t; y++)
		{
			for (double x = -c.between(0, 60); x < c.length; x += c.between(30, 90))
			{
				c.rect(fade(c.random.nextBoolean() ? Color.WHITE : Color.BLACK, c.between(0.02, 0.11)), x, y, c.between(30, 80), 0.6);
			}
		}
		// Light catching the plate at an angle
		double step = Math.max(40, t * 3.2);
		for (double x = step * 0.4; x < c.length; x += step)
		{
			double w = t * 0.45;
			c.polygon(fade(light(c.color, 0.85), 0.3), x + t * 0.5, 0, x + t * 0.5 + w, 0, x + w, t, x, t);
			c.polygon(fade(light(c.color, 0.85), 0.22), x + t * 0.5 + w * 1.3, 0, x + t * 0.5 + w * 1.6, 0, x + w * 1.6, t, x + w * 1.3, t);
		}
	}

	static void liquid(Canvas c)
	{
		c.shade(c.color, c.accent, 0, c.thickness);
		c.rect(fade(light(c.color, 0.75), 0.75), 0, c.thickness * 0.12, c.length, Math.max(1, c.thickness * 0.1));
		c.rect(fade(light(c.color, 0.6), 0.25), 0, c.thickness * 0.22, c.length, c.thickness * 0.14);
		int bubbles = (int) (c.length / Math.max(6, c.thickness * 0.5));
		for (int i = 0; i < bubbles; i++)
		{
			double r = c.between(0.03, 0.09) * c.thickness + 0.5;
			double x = c.between(0, c.length);
			double y = c.between(0.4, 0.92) * c.thickness;
			c.dot(fade(light(c.color, 0.6), 0.45), x, y, r);
		}
	}

	static void molten(Canvas c)
	{
		c.shade(dark(c.color, 0.78), dark(c.color, 0.62), 0, c.thickness);
		double step = Math.max(6, c.thickness * 0.7);
		Path2D.Double cracks = new Path2D.Double();
		double y = c.thickness * 0.5;
		cracks.moveTo(0, y);
		for (double x = step * 0.6; x < c.length + step; x += step * c.between(0.5, 0.9))
		{
			y = c.thickness * c.between(0.25, 0.75);
			cracks.lineTo(x, y);
			// A branch to one of the sides
			cracks.lineTo(x + step * c.between(-0.3, 0.3), c.random.nextBoolean() ? 0 : c.thickness);
			cracks.moveTo(x, y);
		}
		double w = c.thickness;
		c.stroke(fade(c.color, 0.35), Math.max(3, w * 0.42), cracks);
		c.stroke(fade(c.color, 0.8), Math.max(2, w * 0.22), cracks);
		c.stroke(c.accent, Math.max(1, w * 0.09), cracks);
	}

	static void pixels(Canvas c)
	{
		c.smooth(false);
		int p = CornerShape.pixel((int) c.thickness + 2);
		int rows = (int) Math.ceil(c.thickness / p);
		c.flood(c.color);
		c.rect(c.accent, 0, (rows - Math.max(1, Math.round(rows * 0.35f))) * p, c.length, c.thickness);
		if (rows >= 5)
		{
			c.rect(light(c.color, 0.55), 0, p, c.length, p);
			for (int x = 6 * p; x < c.length; x += 9 * p)
			{
				c.rect(c.color, x, p, 2 * p, p);
			}
		}
		else
		{
			c.rect(light(c.color, 0.4), 0, 0, c.length, p);
		}
	}

	static void dithered(Canvas c)
	{
		c.smooth(false);
		int p = CornerShape.pixel((int) c.thickness + 2);
		c.flood(c.color);
		c.g.setColor(c.accent);
		for (int row = 0; row * p < c.thickness; row++)
		{
			double level = (row * p + p / 2.0) / c.thickness * 1.25 - 0.12;
			for (int col = 0; col * p < c.length; col++)
			{
				if (level * 16 > BAYER[row & 3][col & 3] + 0.5)
				{
					c.g.fillRect(col * p, row * p, p, p);
				}
			}
		}
	}

	static void neon(Canvas c)
	{
		c.flood(fade(c.accent, 0.35));
		double mid = c.thickness / 2;
		double[] widths = {0.95, 0.74, 0.55, 0.38};
		for (double w : widths)
		{
			c.rect(fade(c.color, 0.3), 0, mid - c.thickness * w / 2, c.length, c.thickness * w);
		}
		double core = Math.max(1.5, c.thickness * 0.17);
		c.rect(light(c.color, 0.8), 0, mid - core / 2, c.length, core);
	}

	static void hashes(Canvas c)
	{
		double h = c.thickness * 0.66;
		double top = (c.thickness - h) / 2;
		double cell = Math.max(5, c.thickness * 0.55);
		int n = Math.max(1, (int) Math.round(c.length / cell));
		cell = c.length / n;
		double w = Math.max(1, c.thickness * 0.075);
		for (int i = 0; i < n; i++)
		{
			double x = i * cell + cell * 0.12;
			double s = cell * 0.76;
			c.line(c.color, w, x + s * 0.4, top, x + s * 0.2, top + h);
			c.line(c.color, w, x + s * 0.8, top, x + s * 0.6, top + h);
			c.line(c.color, w, x + s * 0.08, top + h * 0.33, x + s, top + h * 0.33);
			c.line(c.color, w, x, top + h * 0.67, x + s * 0.92, top + h * 0.67);
		}
	}

	static void hearts(Canvas c)
	{
		Path2D.Double p = new Path2D.Double();
		p.moveTo(0.5, 0.95);
		p.curveTo(0.1, 0.65, 0, 0.5, 0, 0.32);
		p.curveTo(0, 0.02, 0.4, -0.02, 0.5, 0.25);
		p.curveTo(0.6, -0.02, 1, 0.02, 1, 0.32);
		p.curveTo(1, 0.5, 0.9, 0.65, 0.5, 0.95);
		icons(c, p);
	}

	static void stars(Canvas c)
	{
		double[] xy = new double[20];
		for (int i = 0; i < 10; i++)
		{
			double r = (i & 1) == 0 ? 0.54 : 0.25;
			double a = Math.PI * i / 5 - Math.PI / 2;
			xy[2 * i] = 0.5 + r * Math.cos(a);
			xy[2 * i + 1] = 0.54 + r * Math.sin(a);
		}
		icons(c, Canvas.path(xy));
	}

	static void bolts(Canvas c)
	{
		icons(c, Canvas.path(0.62, 0, 0.14, 0.58, 0.45, 0.58, 0.34, 1, 0.86, 0.4, 0.54, 0.4));
	}

	static void feathers(Canvas c)
	{
		Path2D.Double p = new Path2D.Double();
		p.moveTo(0.02, 0.98);
		p.lineTo(0.2, 0.72);
		p.curveTo(0.1, 0.4, 0.45, 0.05, 0.98, 0.02);
		p.curveTo(0.95, 0.2, 0.9, 0.3, 0.8, 0.4);
		p.lineTo(0.66, 0.42);
		p.lineTo(0.72, 0.54);
		p.curveTo(0.6, 0.72, 0.45, 0.8, 0.28, 0.79);
		p.lineTo(0.1, 1);
		p.closePath();
		icons(c, p);
	}

	/** Upright icons, whatever way the bar runs. */
	private static void icons(Canvas c, Shape unit)
	{
		int n = tenths(c, 1.15);
		double cell = c.length / n;
		double size = Math.min(c.thickness, cell) * 0.94;
		for (int i = 0; i < n; i++)
		{
			AffineTransform at = AffineTransform.getTranslateInstance((i + 0.5) * cell, c.thickness / 2);
			at.concatenate(c.upright);
			at.scale(size, size);
			at.translate(-0.5, -0.5);
			Shape s = at.createTransformedShape(unit);
			c.g.setColor(c.color);
			c.g.fill(s);
			Shape clip = c.g.getClip();
			c.g.clip(s);
			at.translate(-0.12, -0.14);
			c.g.setColor(light(c.color, 0.28));
			c.g.fill(at.createTransformedShape(unit));
			c.g.setClip(clip);
			c.stroke(c.accent, Math.max(0.8, size * 0.06), s);
		}
	}

	static void halftone(Canvas c)
	{
		c.flood(c.color);
		double step = limit(c.thickness * 0.2, 3, 7);
		int row = 0;
		for (double y = c.thickness; y > -step; y -= step * 0.6, row++)
		{
			double r = step * 0.46 * Math.pow(limit(y / c.thickness, 0, 1), 0.8);
			for (double x = (row & 1) * step / 2; x < c.length + step; x += step)
			{
				c.dot(c.accent, x, y, r);
			}
		}
	}

	static void woven(Canvas c)
	{
		c.flood(dark(c.color, 0.35));
		double s = limit(c.thickness * 0.17, 2, 7);
		int rows = (int) Math.ceil(c.thickness / s);
		int cols = (int) Math.ceil(c.length / s);
		for (int y = 0; y < rows; y++)
		{
			for (int x = 0; x < cols; x++)
			{
				boolean over = ((x + y) & 1) == 0;
				Color thread = mix(over ? c.color : c.accent, Color.BLACK, c.random.nextDouble() * 0.12);
				double inset = s * 0.12;
				c.rect(thread, x * s + (over ? 0 : inset), y * s + (over ? inset : 0),
					s - (over ? 0 : 2 * inset), s - (over ? 2 * inset : 0));
			}
		}
		// A lighter band down the middle, like a heraldic stripe
		c.rect(fade(light(c.color, 0.7), 0.3), 0, c.thickness * 0.38, c.length, c.thickness * 0.24);
	}

	static void scanlines(Canvas c)
	{
		c.flood(fade(c.color, 0.42));
		c.shade(fade(c.color, 0.5), fade(c.color, 0), 0, c.thickness * 0.5);
		for (int y = 0; y < c.thickness; y += 3)
		{
			c.rect(fade(light(c.color, 0.35), 0.75), 0, y, c.length, 1);
		}
		double step = Math.max(8, c.thickness);
		for (double x = step; x < c.length; x += step)
		{
			c.rect(fade(c.accent, 0.35), x, 0, 1, c.thickness);
		}
	}

	static void wash(Canvas c)
	{
		c.flood(fade(c.color, 0.62));
		int blots = (int) (c.length / Math.max(3, c.thickness * 0.3));
		for (int i = 0; i < blots; i++)
		{
			double r = c.thickness * c.between(0.2, 0.6);
			double x = c.between(0, c.length);
			double y = c.between(0, c.thickness);
			Color tint = c.random.nextInt(3) == 0 ? light(c.color, 0.5) : mix(c.color, c.accent, c.random.nextDouble());
			c.dot(fade(tint, 0.2), x, y, r);
			c.stroke(fade(c.accent, 0.13), 0.8, new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
		}
		// Pigment gathers at the edges
		double e = Math.max(1, c.thickness * 0.07);
		c.rect(fade(c.accent, 0.45), 0, 0, c.length, e);
		c.rect(fade(c.accent, 0.6), 0, c.thickness - e, c.length, e);
	}

	static void wood(Canvas c)
	{
		c.shade(light(c.color, 0.1), c.accent, 0, c.thickness);
		double step = limit(c.thickness * 0.16, 2, 6);
		for (double y = step / 2; y < c.thickness; y += step)
		{
			Path2D.Double grain = new Path2D.Double();
			grain.moveTo(0, y);
			for (double x = 0; x < c.length; x += 24)
			{
				double d = c.between(-0.5, 0.5) * step;
				grain.curveTo(x + 8, y + d, x + 16, y - d, x + 24, y);
			}
			c.stroke(fade(dark(c.accent, 0.45), c.between(0.3, 0.7)), 0.9, grain);
		}
		double board = Math.max(24, c.thickness * 2.4);
		for (double x = board; x < c.length - 6; x += board)
		{
			c.rect(dark(c.accent, 0.6), x, 0, 1, c.thickness);
			c.rect(fade(light(c.color, 0.5), 0.5), x + 1, 0, 1, c.thickness);
			if (c.thickness >= 12)
			{
				c.dot(dark(c.accent, 0.65), x + 4, c.thickness * 0.25, 1);
				c.dot(dark(c.accent, 0.65), x + 4, c.thickness * 0.75, 1);
			}
		}
	}

	static void bands(Canvas c)
	{
		double t = c.thickness;
		c.flood(c.color);
		c.rect(light(c.color, 0.35), 0, 0, c.length, t * 0.14);
		c.rect(c.accent, 0, t * 0.22, c.length, t * 0.1);
		c.rect(c.accent, 0, t * 0.7, c.length, t * 0.1);
		c.rect(dark(c.color, 0.3), 0, t * 0.88, c.length, t * 0.12);
		double s = t * 0.34;
		if (s >= 3)
		{
			for (double x = 0; x < c.length; x += s)
			{
				c.polygon(light(c.color, 0.5), x + s / 2, t * 0.38, x + s * 0.88, t * 0.51, x + s / 2, t * 0.64, x + s * 0.12, t * 0.51);
			}
		}
	}

	static void tiles(Canvas c)
	{
		c.flood(dark(c.accent, 0.6));
		int rows = (int) limit(Math.round(c.thickness / 5.5), 1, 7);
		double s = c.thickness / rows;
		for (int y = 0; y < rows; y++)
		{
			for (double x = 0; x < c.length; x += s)
			{
				Color tile = mix(c.color, c.accent, c.random.nextDouble());
				int k = c.random.nextInt(9);
				tile = k == 0 ? light(tile, 0.55) : k < 3 ? light(tile, 0.2) : tile;
				c.rect(tile, x + 0.4, y * s + 0.4, s - 0.9, s - 0.9);
			}
		}
	}

	static void twist(Canvas c)
	{
		c.flood(c.color);
		double t = c.thickness;
		double w = Math.max(4, t * 0.5);
		for (double x = -t; x < c.length + t; x += 2 * w)
		{
			Path2D.Double p = new Path2D.Double();
			p.moveTo(x, t);
			p.curveTo(x + t * 0.1, t * 0.5, x + t * 0.8, t * 0.5, x + t * 0.9, 0);
			p.lineTo(x + t * 0.9 + w, 0);
			p.curveTo(x + t * 0.8 + w, t * 0.5, x + t * 0.1 + w, t * 0.5, x + w, t);
			p.closePath();
			c.g.setColor(c.accent);
			c.g.fill(p);
		}
		round(c);
	}

	/** Light and shadow of a round bar. */
	private static void round(Canvas c)
	{
		double t = c.thickness;
		Color shine = fade(Color.WHITE, c.color.getAlpha() / 255.0);
		Color shadow = fade(Color.BLACK, c.color.getAlpha() / 255.0);
		c.shade(fade(shadow, 0.12), fade(shine, 0.4), 0, t * 0.28);
		c.shade(fade(shine, 0.4), fade(shine, 0), t * 0.28, t * 0.2);
		c.shade(fade(shadow, 0), fade(shadow, 0.38), t * 0.55, t * 0.45);
	}

	static void smoke(Canvas c)
	{
		c.shade(dark(c.color, 0.45), dark(c.accent, 0.35), 0, c.thickness);
		int puffs = (int) (c.length / Math.max(2, c.thickness * 0.16));
		for (int i = 0; i < puffs; i++)
		{
			double r = c.thickness * c.between(0.25, 0.7);
			soft(c, c.random.nextInt(3) == 0 ? light(c.accent, 0.3) : c.color,
				c.between(0, c.length), c.between(0, c.thickness), r, 0.5);
		}
	}

	static void soft(Canvas c, Color color, double x, double y, double r, double strength)
	{
		if (r < 0.5)
		{
			return;
		}
		c.g.setPaint(new RadialGradientPaint((float) x, (float) y, (float) r, new float[]{0, 1},
			new Color[]{fade(color, strength), fade(color, 0)}));
		c.g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
	}

	static void cracked(Canvas c)
	{
		c.shade(light(c.color, 0.12), c.accent, 0, c.thickness);
		double step = Math.max(9, c.thickness * 1.1);
		for (double x = step / 2; x < c.length; x += step * c.between(0.7, 1.3))
		{
			Path2D.Double crack = new Path2D.Double();
			double px = x;
			crack.moveTo(px, 0);
			for (double y = 0; y < c.thickness * c.between(0.55, 1.1); y += Math.max(2, c.thickness * 0.17))
			{
				px += c.between(-0.2, 0.24) * c.thickness;
				crack.lineTo(px, y + c.thickness * 0.17);
			}
			c.stroke(dark(c.accent, 0.7), Math.max(0.9, c.thickness * 0.055), crack);
			AffineTransform shift = AffineTransform.getTranslateInstance(1, 0.4);
			c.stroke(fade(light(c.color, 0.5), 0.4), 0.7, shift.createTransformedShape(crack));
		}
		for (int i = 0; i < c.length / 14; i++)
		{
			c.dot(fade(dark(c.accent, 0.5), 0.6), c.between(0, c.length), c.between(0, c.thickness), c.between(0.4, 1.1));
		}
	}

	/** A thin rule along the far side; the rest of the bar stays empty for the number. */
	static void rule(Canvas c)
	{
		c.g.setColor(c.color);
		c.g.fill(Canvas.lane(c.outline, 0, ruleWidth(c.thickness)));
	}

	static double ruleWidth(double thickness)
	{
		return Math.round(limit(thickness * 0.2, 2, 6));
	}

	static void beads(Canvas c)
	{
		int n = tenths(c, 1.05);
		double cell = c.length / n;
		double r = Math.min(cell, c.thickness) / 2 * 0.94;
		double mid = c.thickness / 2;
		c.rect(dark(c.accent, 0.3), 0, mid - Math.max(0.5, r * 0.1), c.length, Math.max(1, r * 0.2));
		for (int i = 0; i < n; i++)
		{
			double x = (i + 0.5) * cell;
			boolean marker = n >= 10 && i % 5 == 4;
			Color base = marker ? c.accent : c.color;
			c.g.setPaint(new RadialGradientPaint((float) (x - r * 0.3), (float) (mid - r * 0.35), (float) Math.max(1, r * 1.35),
				new float[]{0, 0.35f, 1}, new Color[]{light(base, 0.7), base, dark(base, 0.6)}));
			c.g.fill(new Ellipse2D.Double(x - r, mid - r, 2 * r, 2 * r));
		}
	}

	static void chevrons(Canvas c)
	{
		c.flood(c.accent);
		double w = Math.max(4, c.thickness * 0.42);
		double tip = c.thickness * 0.42;
		int i = 0;
		for (double x = -tip - w; x < c.length + w; x += 2 * w, i++)
		{
			c.polygon(c.color, x, 0, x + w, 0, x + w + tip, c.thickness / 2, x + w, c.thickness, x, c.thickness, x + tip, c.thickness / 2);
		}
	}

	/** Leaded glass. */
	static void panes(Canvas c)
	{
		double t = c.thickness;
		double step = Math.max(6, t * 0.75);
		Color lead = dark(c.accent, 0.8);
		double leadWidth = Math.max(1, t * 0.07);
		double x = -step;
		double bend = t / 2;
		while (x < c.length + step)
		{
			double next = x + step * c.between(0.75, 1.35);
			double slantTop = c.between(-0.3, 0.3) * step;
			double nextBend = t * c.between(0.3, 0.7);
			double[][] pieces = {
				{x + slantTop, 0, next + slantTop, 0, next, nextBend, x, bend},
				{x, bend, next, nextBend, next - slantTop, t, x - slantTop, t}};
			for (double[] piece : pieces)
			{
				Color glass = mix(c.color, c.accent, c.random.nextInt(4) / 3.0);
				c.polygon(light(glass, c.random.nextInt(3) * 0.18), piece);
				c.stroke(lead, leadWidth, Canvas.path(piece));
			}
			x = next;
			bend = nextBend;
		}
		c.shade(fade(light(c.color, 0.9), 0.35), fade(light(c.color, 0.9), 0), 0, t * 0.4);
	}

	static void circuit(Canvas c)
	{
		c.flood(dark(c.color, 0.62));
		double t = c.thickness;
		int lanes = (int) limit(Math.round(t / 6), 1, 6);
		double lane = t / lanes;
		double w = limit(t * 0.06, 1, 2.2);
		for (int i = 0; i < lanes; i++)
		{
			double y = (i + 0.5) * lane;
			double x = c.between(-20, 0);
			while (x < c.length)
			{
				double run = c.between(1.2, 3.5) * t;
				boolean step = lanes > 1 && c.random.nextBoolean();
				double y2 = step ? y + (i == 0 ? lane : -lane) * 0.5 : y;
				Color trace = mix(c.color, c.accent, c.random.nextDouble());
				c.line(trace, w, x, y, x + run * 0.6, y);
				c.line(trace, w, x + run * 0.6, y, x + run * 0.6 + Math.abs(y2 - y), y2);
				c.line(trace, w, x + run * 0.6 + Math.abs(y2 - y), y2, x + run, y2);
				c.dot(light(c.accent, 0.4), x + run, y2, w * 1.4);
				x += run + w * 6;
			}
		}
	}

	static void columns(Canvas c)
	{
		double step = limit(c.thickness * 0.24, 3, 8);
		int n = Math.max(1, (int) Math.round(c.length / step));
		step = c.length / n;
		for (int i = 0; i < n; i++)
		{
			double wave = 0.55 + 0.25 * Math.sin(i * 0.55) + 0.2 * Math.sin(i * 1.7 + 1);
			double h = c.thickness * limit(wave, 0.22, 1);
			c.rect(mix(c.color, c.accent, limit((c.thickness - h) / c.thickness, 0, 1)),
				i * step, c.thickness - h, step * 0.62, h);
		}
	}

	static void starry(Canvas c)
	{
		c.shade(c.accent, c.color, 0, c.thickness);
		for (int i = 0; i < 6; i++)
		{
			soft(c, light(c.color, 0.25), c.between(0, c.length), c.between(0.3, 1) * c.thickness, c.thickness * c.between(0.6, 1.4), 0.35);
		}
		for (int i = 0; i < c.length * c.thickness / 60; i++)
		{
			c.dot(fade(light(c.color, 0.85), c.between(0.3, 1)), c.between(0, c.length), c.between(0, c.thickness), c.between(0.35, 0.9));
		}
		double big = limit(c.thickness * 0.15, 1.5, 5);
		for (double x = c.thickness * 0.8; x < c.length; x += c.thickness * c.between(1.6, 3))
		{
			double y = c.between(0.25, 0.75) * c.thickness;
			Color star = light(c.color, 0.92);
			c.polygon(star, x - big, y, x, y - big * 0.2, x + big, y, x, y + big * 0.2);
			c.polygon(star, x, y - big, x + big * 0.2, y, x, y + big, x - big * 0.2, y);
		}
	}

	static void honeycomb(Canvas c)
	{
		c.flood(dark(c.accent, 0.35));
		double r = limit(c.thickness * 0.27, 3, 11);
		double w = r * Math.sqrt(3);
		int row = 0;
		for (double y = 0; y < c.thickness + r; y += r * 1.5, row++)
		{
			for (double x = (row & 1) * w / 2; x < c.length + w; x += w)
			{
				double k = r * 0.88;
				double hw = k * Math.sqrt(3) / 2;
				Color wax = mix(c.color, c.accent, c.random.nextDouble() * 0.75);
				c.polygon(wax, x, y - k, x + hw, y - k / 2, x + hw, y + k / 2, x, y + k, x - hw, y + k / 2, x - hw, y - k / 2);
				c.polygon(fade(light(c.color, 0.7), 0.4), x, y - k, x + hw, y - k / 2, x, y - k * 0.15, x - hw, y - k / 2);
			}
		}
	}

	static void lamps(Canvas c)
	{
		int rows = (int) limit(Math.round(c.thickness / 5), 1, 8);
		double s = c.thickness / rows;
		int cols = Math.max(1, (int) Math.round(c.length / s));
		double sx = c.length / cols;
		for (int y = 0; y < rows; y++)
		{
			for (int x = 0; x < cols; x++)
			{
				double cx = (x + 0.5) * sx;
				double cy = (y + 0.5) * s;
				c.dot(mix(c.color, c.accent, rows == 1 ? 0 : (double) y / (rows - 1)), cx, cy, s * 0.4);
				c.dot(fade(light(c.color, 0.8), 0.7), cx - s * 0.08, cy - s * 0.08, s * 0.14);
			}
		}
	}

	/** Engraved glyphs on a metal sheen. */
	static void glyphs(Canvas c)
	{
		c.shade(light(c.color, 0.18), c.accent, 0, c.thickness);
		c.rect(fade(light(c.color, 0.6), 0.35), 0, c.thickness * 0.12, c.length, Math.max(1, c.thickness * 0.06));
		double h = c.thickness * 0.5;
		double top = c.thickness * 0.27;
		if (h < 5)
		{
			return;
		}
		for (double x = h * 0.6; x < c.length - h * 0.6; x += h * 1.25)
		{
			Path2D.Double glyph = new Path2D.Double();
			double w = h * 0.5;
			glyph.moveTo(x, top);
			glyph.lineTo(x, top + h);
			for (int i = 0; i < 2; i++)
			{
				double y = top + h * c.random.nextInt(3) / 4;
				glyph.moveTo(x, y);
				glyph.lineTo(x + w, y + h * (c.random.nextInt(3) - 1) / 4 + h * 0.12);
			}
			if (c.random.nextBoolean())
			{
				glyph.moveTo(x + w, top);
				glyph.lineTo(x + w, top + h);
			}
			double line = Math.max(1, h * 0.13);
			c.stroke(fade(light(c.color, 0.75), 0.5), line, AffineTransform.getTranslateInstance(0.8, 0.8).createTransformedShape(glyph));
			c.stroke(dark(c.accent, 0.55), line, glyph);
		}
	}
}
