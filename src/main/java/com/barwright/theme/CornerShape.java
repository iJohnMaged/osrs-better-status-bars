package com.barwright.theme;

import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;

/** Outline of a bar. */
public enum CornerShape
{
	/** Setting only: use the theme's own. */
	THEME("From theme"),
	SQUARE("Square"),
	ROUNDED("Rounded"),
	PILL("Pill"),
	CHAMFER("Cut corners"),
	TICKET("Scooped corners"),
	STEPPED("Stepped"),
	SLANTED("Slanted"),
	POINTED("Pointed ends"),
	ARROW("Arrow"),
	TAPERED("Tapered"),
	SWALLOWTAIL("Swallowtail"),
	RAGGED("Torn edge");

	/** Thinner bars are plain rectangles: there is no room for a silhouette. */
	private static final int MIN_THICKNESS = 6;

	private final String label;

	CornerShape(String label)
	{
		this.label = label;
	}

	/** The outline for a bar that fills towards positive x, from 0,0 to length,thickness. */
	Shape create(int length, int thickness)
	{
		double l = length;
		double t = thickness;
		if (thickness < MIN_THICKNESS || length < thickness)
		{
			return new Rectangle(0, 0, length, thickness);
		}
		switch (this)
		{
			case ROUNDED:
				double arc = Math.min(14, t * 0.55);
				return new RoundRectangle2D.Double(0, 0, l, t, arc, arc);
			case PILL:
				return new RoundRectangle2D.Double(0, 0, l, t, t, t);
			case CHAMFER:
				double c = Math.min(12, t * 0.3);
				return polygon(c, 0, l - c, 0, l, c, l, t - c, l - c, t, c, t, 0, t - c, 0, c);
			case TICKET:
				return ticket(l, t, Math.min(12, t * 0.3));
			case STEPPED:
				return stepped(length, thickness);
			case SLANTED:
				double s = t * 0.45;
				return polygon(s, 0, l, 0, l - s, t, 0, t);
			case POINTED:
				double p = t * 0.45;
				return polygon(p, 0, l - p, 0, l, t / 2, l - p, t, p, t, 0, t / 2);
			case ARROW:
				double a = t * 0.5;
				return polygon(0, 0, l - a, 0, l, t / 2, l - a, t, 0, t);
			case TAPERED:
				return polygon(0, 0, l, t * 0.2, l, t * 0.8, 0, t);
			case SWALLOWTAIL:
				return polygon(0, 0, l, 0, l - t * 0.4, t / 2, l, t, 0, t);
			case RAGGED:
				return ragged(l, t);
			default:
				return new Rectangle2D.Double(0, 0, l, t);
		}
	}

	/** Pixel-art outlines stay hard-edged. */
	boolean isPixelated()
	{
		return this == STEPPED;
	}

	/** Size of one art pixel on a bar this thick. */
	static int pixel(int thickness)
	{
		return Math.max(1, Math.round(thickness / 11f));
	}

	private static Shape polygon(double... xy)
	{
		Path2D.Double path = new Path2D.Double();
		path.moveTo(xy[0], xy[1]);
		for (int i = 2; i < xy.length; i += 2)
		{
			path.lineTo(xy[i], xy[i + 1]);
		}
		path.closePath();
		return path;
	}

	private static Shape ticket(double l, double t, double r)
	{
		// Quarter circles curving inwards
		double k = r * 0.4477;
		Path2D.Double path = new Path2D.Double();
		path.moveTo(r, 0);
		path.lineTo(l - r, 0);
		path.curveTo(l - r, r - k, l - k, r, l, r);
		path.lineTo(l, t - r);
		path.curveTo(l - k, t - r, l - r, t - k, l - r, t);
		path.lineTo(r, t);
		path.curveTo(r, t - k, k, t - r, 0, t - r);
		path.lineTo(0, r);
		path.curveTo(k, r, r, r - k, r, 0);
		path.closePath();
		return path;
	}

	private static Shape stepped(int l, int t)
	{
		int p = pixel(t);
		int q = 2 * p;
		return polygon(q, 0, l - q, 0, l - q, p, l - p, p, l - p, q, l, q,
			l, t - q, l - p, t - q, l - p, t - p, l - q, t - p, l - q, t,
			q, t, q, t - p, p, t - p, p, t - q, 0, t - q, 0, q, p, q, p, p, q, p);
	}

	private static Shape ragged(double l, double t)
	{
		Random random = new Random(7);
		double depth = Math.min(3, t * 0.12);
		Path2D.Double path = new Path2D.Double();
		path.moveTo(depth, depth);
		double step = Math.max(3, t * 0.22);
		for (double x = depth + step; x < l - depth; x += step * (0.6 + random.nextDouble()))
		{
			path.lineTo(x, random.nextDouble() * depth);
		}
		for (double y = depth; y < t - depth; y += step * (0.5 + random.nextDouble() * 0.6))
		{
			path.lineTo(l - random.nextDouble() * depth * 1.6, y);
		}
		for (double x = l - depth; x > depth; x -= step * (0.6 + random.nextDouble()))
		{
			path.lineTo(x, t - random.nextDouble() * depth);
		}
		for (double y = t - depth; y > depth; y -= step * (0.5 + random.nextDouble() * 0.6))
		{
			path.lineTo(random.nextDouble() * depth * 1.6, y);
		}
		path.closePath();
		return path;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
