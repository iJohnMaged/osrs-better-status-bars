package com.barwright.theme;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.FlatteningPathIterator;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Where a frame paints. Everything is in screen space, so light always comes from the top left. */
final class FrameCanvas
{
	final Graphics2D g;
	/** Painted under the fill instead of over it. */
	final Graphics2D under;
	final Shape outer;
	final Shape inner;
	/** Outer without inner. */
	final Area ring;
	final Color color;
	final Color accent;
	final int border;
	final int margin;
	final int nub;
	final int width;
	final int height;
	final int thickness;
	final boolean horizontal;
	/** From the fill's space to the screen. */
	final AffineTransform along;
	final Random random = new Random(42);

	FrameCanvas(Graphics2D g, Graphics2D under, Shape outer, Shape inner, BarStyle style, int width, int height,
		boolean horizontal, AffineTransform along)
	{
		this.g = g;
		this.under = under;
		this.outer = outer;
		this.inner = inner;
		this.ring = new Area(outer);
		this.ring.subtract(new Area(inner));
		this.color = style.getFrameColor();
		this.accent = style.getFrameAccent();
		this.width = width;
		this.height = height;
		this.horizontal = horizontal;
		this.along = along;
		this.thickness = horizontal ? height : width;
		int size = Math.min(width, height);
		this.border = style.getFrame().border(size);
		this.margin = style.getFrame().margin(size);
		this.nub = style.getFrame().nub(size);
	}

	void fill(Color c, Shape s)
	{
		g.setColor(c);
		g.fill(s);
	}

	void stroke(Color c, double w, Shape s)
	{
		g.setColor(c);
		g.setStroke(new BasicStroke((float) w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(s);
	}

	/** Lights the rims of the ring as if it stood out of the screen. */
	void raise(Color base, double strength)
	{
		double d = border >= 4 ? 1.3 : 1;
		if (border < 2)
		{
			return;
		}
		fill(Colors.light(base, strength), cut(ring, moved(outer, d, d)));
		fill(Colors.dark(base, strength), cut(ring, moved(outer, -d, -d)));
		if (border >= 3)
		{
			fill(Colors.dark(base, strength), both(ring, moved(inner, -d, -d)));
			fill(Colors.light(base, strength * 0.7), both(ring, moved(inner, d, d)));
		}
	}

	static Shape moved(Shape s, double dx, double dy)
	{
		return AffineTransform.getTranslateInstance(dx, dy).createTransformedShape(s);
	}

	static Area cut(Shape s, Shape hole)
	{
		Area area = new Area(s);
		area.subtract(new Area(hole));
		return area;
	}

	static Area both(Shape a, Shape b)
	{
		Area area = new Area(a);
		area.intersect(new Area(b));
		return area;
	}

	/** Points evenly spaced along the middle of the ring. */
	List<Point2D> walk(double step)
	{
		double half = border / 2.0;
		Area middle = new Area(outer);
		middle.subtract(new Area(new BasicStroke(border, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER).createStrokedShape(outer)));
		List<Point2D> points = new ArrayList<>();
		PathIterator it = new FlatteningPathIterator(middle.getPathIterator(null), 0.3);
		double[] at = new double[6];
		double sx = 0;
		double sy = 0;
		double x = 0;
		double y = 0;
		double left = half;
		for (; !it.isDone(); it.next())
		{
			int type = it.currentSegment(at);
			if (type == PathIterator.SEG_MOVETO)
			{
				sx = x = at[0];
				sy = y = at[1];
				continue;
			}
			double tx = type == PathIterator.SEG_CLOSE ? sx : at[0];
			double ty = type == PathIterator.SEG_CLOSE ? sy : at[1];
			double distance = Math.hypot(tx - x, ty - y);
			double done = left;
			for (; done < distance; done += step)
			{
				points.add(new Point2D.Double(x + (tx - x) * done / distance, y + (ty - y) * done / distance));
			}
			left = done - distance;
			x = tx;
			y = ty;
		}
		return points;
	}
}
