package com.barwright.theme;

import static com.barwright.theme.Colors.dark;
import static com.barwright.theme.Colors.fade;
import static com.barwright.theme.Colors.light;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.LinearGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** The painters behind {@link FrameStyle}. */
final class Frames
{
	private Frames()
	{
	}

	static void none(FrameCanvas c)
	{
	}

	static void solid(FrameCanvas c)
	{
		c.fill(c.color, c.ring);
	}

	static void doubleLine(FrameCanvas c)
	{
		c.fill(c.color, c.ring);
		if (c.border >= 3)
		{
			// Rims in the frame colour with a channel between them
			Shape channel = FrameCanvas.cut(FrameCanvas.cut(c.ring, rim(c.outer, 1)), rim(c.inner, 1));
			c.fill(c.accent, channel);
		}
	}

	private static Shape rim(Shape s, double w)
	{
		return new BasicStroke((float) (2 * w), BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER).createStrokedShape(s);
	}

	static void inset(FrameCanvas c)
	{
		c.fill(c.color, c.ring);
		if (c.border >= 2)
		{
			c.fill(dark(c.color, 0.5), FrameCanvas.cut(c.ring, FrameCanvas.moved(c.outer, 1, 1)));
			c.fill(c.accent, FrameCanvas.cut(c.ring, FrameCanvas.moved(c.outer, -1, -1)));
		}
	}

	static void stone(FrameCanvas c)
	{
		c.fill(c.color, c.ring);
		Shape clip = c.g.getClip();
		c.g.clip(c.ring);
		for (int i = 0; i < c.width * c.height / 12; i++)
		{
			c.g.setColor(fade(c.random.nextBoolean() ? c.accent : dark(c.color, 0.35), 0.55));
			c.g.fillRect(c.random.nextInt(c.width), c.random.nextInt(c.height), 1 + c.random.nextInt(2), 1);
		}
		if (c.border >= 3)
		{
			// Joints between blocks
			double block = Math.max(18, c.thickness * 1.5);
			c.g.setColor(dark(c.color, 0.5));
			for (double x = block; x < Math.max(c.width, c.height) - 6; x += block)
			{
				if (c.horizontal)
				{
					c.g.fill(new Rectangle2D.Double(x, 0, 1, c.border));
					c.g.fill(new Rectangle2D.Double(x - block / 2, c.height - c.border, 1, c.border));
				}
				else
				{
					c.g.fill(new Rectangle2D.Double(0, x, c.border, 1));
					c.g.fill(new Rectangle2D.Double(c.width - c.border, x - block / 2, c.border, 1));
				}
			}
		}
		c.g.setClip(clip);
		c.raise(c.color, 0.42);
	}

	static void riveted(FrameCanvas c)
	{
		c.fill(c.color, c.ring);
		c.raise(c.color, 0.4);
		if (c.border >= 3)
		{
			double r = c.border * 0.27;
			for (Point2D p : c.walk(Math.max(9, c.thickness * 0.75)))
			{
				c.fill(dark(c.color, 0.6), circle(p.getX() + 0.5, p.getY() + 0.5, r + 0.3));
				c.fill(c.accent, circle(p.getX(), p.getY(), r));
				c.fill(light(c.accent, 0.6), circle(p.getX() - r * 0.3, p.getY() - r * 0.3, r * 0.4));
			}
		}
	}

	private static Shape circle(double x, double y, double r)
	{
		return new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r);
	}

	static void gilded(FrameCanvas c)
	{
		c.g.setPaint(new LinearGradientPaint(0, 0, c.horizontal ? c.width * 0.02f : c.width, c.horizontal ? c.height : c.height * 0.02f,
			new float[]{0, 0.3f, 0.55f, 0.8f, 1},
			new Color[]{light(c.color, 0.55), c.color, light(c.color, 0.35), c.accent, c.color}));
		c.g.fill(c.ring);
		c.raise(c.color, 0.45);
		if (c.border >= 2 && c.thickness >= 12)
		{
			// Jewelled bosses at the ends and the middle of the long sides
			double r = Math.min(c.border * 0.95, 6);
			double cx = c.width / 2.0;
			double cy = c.height / 2.0;
			if (c.horizontal)
			{
				boss(c, cx, r, r);
				boss(c, cx, c.height - r, r);
				boss(c, r, cy, r);
				boss(c, c.width - r, cy, r);
			}
			else
			{
				boss(c, r, cy, r);
				boss(c, c.width - r, cy, r);
				boss(c, cx, r, r);
				boss(c, cx, c.height - r, r);
			}
		}
	}

	private static void boss(FrameCanvas c, double x, double y, double r)
	{
		c.fill(dark(c.accent, 0.5), diamond(x, y, r));
		c.fill(light(c.color, 0.3), diamond(x, y, r * 0.78));
		c.fill(light(c.color, 0.85), diamond(x - r * 0.12, y - r * 0.12, r * 0.32));
	}

	private static Shape diamond(double x, double y, double r)
	{
		return Canvas.path(x, y - r, x + r, y, x, y + r, x - r, y);
	}

	static void wooden(FrameCanvas c)
	{
		c.fill(c.color, c.ring);
		Shape clip = c.g.getClip();
		c.g.clip(c.ring);
		for (double at = 0.5; at < c.thickness; at += 1.7)
		{
			c.g.setColor(fade(c.random.nextBoolean() ? c.accent : dark(c.color, 0.45), 0.5));
			c.g.setStroke(new BasicStroke(0.8f));
			double drift = c.random.nextDouble() * 2 - 1;
			c.g.draw(c.horizontal ? new Line2D.Double(0, at, c.width, at + drift) : new Line2D.Double(at, 0, at + drift, c.height));
		}
		c.g.setClip(clip);
		c.raise(c.color, 0.38);
		if (c.border >= 3)
		{
			// Posts at both ends, held by a nail
			double post = c.border * 1.7;
			for (int end = 0; end < 2; end++)
			{
				double at = end == 0 ? 0 : Math.max(c.width, c.height) - post;
				Shape s = c.horizontal ? new Rectangle2D.Double(at, 0, post, c.height) : new Rectangle2D.Double(0, at, c.width, post);
				Shape inside = FrameCanvas.both(s, c.outer);
				c.fill(dark(c.color, 0.12), inside);
				c.stroke(dark(c.color, 0.55), 0.9, FrameCanvas.both(inside, shrunk(c.outer, 0.5)));
				Rectangle2D b = s.getBounds2D();
				double off = c.border * 0.55;
				nail(c, c.horizontal ? b.getCenterX() : off + 1, c.horizontal ? off + 1 : b.getCenterY());
				nail(c, c.horizontal ? b.getCenterX() : c.width - off - 1, c.horizontal ? c.height - off - 1 : b.getCenterY());
			}
		}
	}

	private static Shape shrunk(Shape s, double by)
	{
		return FrameCanvas.cut(s, rim(s, by));
	}

	private static void nail(FrameCanvas c, double x, double y)
	{
		c.fill(dark(c.color, 0.75), circle(x, y, 1.3));
		c.fill(new Color(190, 190, 185), circle(x - 0.3, y - 0.3, 0.7));
	}

	static void rope(FrameCanvas c)
	{
		c.fill(dark(c.color, 0.55), c.ring);
		if (c.border < 2)
		{
			c.fill(c.color, c.ring);
			return;
		}
		double b = c.border;
		Shape clip = c.g.getClip();
		c.g.clip(c.outer);
		for (Point2D p : c.walk(b * 0.72))
		{
			double x = p.getX();
			double y = p.getY();
			double d = b * 0.32;
			Shape strand = new Line2D.Double(x - d, y + d, x + d, y - d);
			c.stroke(dark(c.accent, 0.35), b * 0.62, strand);
			c.stroke(c.color, b * 0.42, strand);
			c.stroke(light(c.color, 0.5), Math.max(0.6, b * 0.14), FrameCanvas.moved(strand, -b * 0.08, -b * 0.08));
		}
		c.g.setClip(clip);
	}

	/** Two roots winding round each other, with a leaf here and there. */
	static void roots(FrameCanvas c)
	{
		c.fill(dark(c.color, 0.6), c.ring);
		if (c.border < 2)
		{
			c.fill(c.color, c.ring);
			return;
		}
		double b = c.border;
		Shape clip = c.g.getClip();
		c.g.clip(c.outer);
		double step = Math.max(1, b * 0.3);
		List<Point2D> points = c.walk(step);
		double cx = c.width / 2.0;
		double cy = c.height / 2.0;
		for (int strand = 0; strand < 2; strand++)
		{
			for (int i = 0; i < points.size(); i++)
			{
				Point2D p = points.get(i);
				boolean side = c.horizontal ? p.getY() > b && p.getY() < c.height - b : p.getX() < b || p.getX() > c.width - b;
				double sway = Math.sin(i * step / b * 0.9 + strand * Math.PI) * b * 0.28;
				double x = p.getX() + (side ? sway : 0);
				double y = p.getY() + (side ? 0 : sway);
				double r = b * 0.27;
				c.fill(dark(c.color, 0.5), circle(x, y, r + 0.5));
				c.fill(strand == 0 ? c.color : light(c.color, 0.22), circle(x, y, r));
				c.fill(light(c.color, 0.45), circle(x - r * 0.35, y - r * 0.35, r * 0.35));
			}
		}
		int every = (int) Math.max(6, c.thickness * 1.3 / step);
		for (int i = every / 2; i < points.size(); i += every)
		{
			Point2D p = points.get(i);
			double dx = p.getX() < cx ? 1 : -1;
			double dy = p.getY() < cy ? 1 : -1;
			double s = b * 0.75;
			Shape leaf = Canvas.path(p.getX() - dx * s * 0.6, p.getY() - dy * s * 0.4, p.getX() + dx * s * 0.2, p.getY() - dy * s * 0.5,
				p.getX() + dx * s, p.getY() + dy * s * 0.6, p.getX() - dx * s * 0.2, p.getY() + dy * s * 0.4);
			c.stroke(dark(c.accent, 0.6), 1, leaf);
			c.fill(c.accent, leaf);
		}
		c.g.setClip(clip);
	}

	static void bone(FrameCanvas c)
	{
		c.fill(dark(c.color, 0.55), c.ring);
		if (c.border < 2)
		{
			c.fill(c.color, c.ring);
			return;
		}
		// A long bone down each side
		double r = Math.min(c.border * 0.95, c.thickness * 0.2);
		double shaft = c.border * 0.75;
		double length = Math.max(c.width, c.height);
		for (int side = 0; side < 2; side++)
		{
			double mid = side == 0 ? r : c.thickness - r;
			double edge = side == 0 ? 0.5 : c.thickness - 0.5 - shaft;
			Shape[] parts = {
				place(c, r, edge, length - 2 * r, shaft),
				knob(c, r, mid, r), knob(c, length - r, mid, r),
				knob(c, r * 2.1, side == 0 ? r * 0.8 : c.thickness - r * 0.8, r * 0.8),
				knob(c, length - r * 2.1, side == 0 ? r * 0.8 : c.thickness - r * 0.8, r * 0.8)};
			for (Shape s : parts)
			{
				c.stroke(dark(c.color, 0.65), 1.4, FrameCanvas.both(s, shrunk(new Rectangle(0, 0, c.width, c.height), 0.7)));
			}
			for (Shape s : parts)
			{
				c.fill(c.color, s);
			}
			c.fill(fade(c.accent, 0.8), place(c, r * 2, edge + shaft * 0.62, length - 4 * r, shaft * 0.38));
			c.fill(light(c.color, 0.6), knob(c, r * 0.8, mid - r * 0.25, r * 0.35));
			c.fill(light(c.color, 0.6), knob(c, length - r * 1.2, mid - r * 0.25, r * 0.35));
		}
	}

	private static Shape place(FrameCanvas c, double x, double y, double w, double h)
	{
		return c.horizontal ? new Rectangle2D.Double(x, y, w, h) : new Rectangle2D.Double(y, x, h, w);
	}

	private static Shape knob(FrameCanvas c, double x, double y, double r)
	{
		return c.horizontal ? circle(x, y, r) : circle(y, x, r);
	}

	static void spiked(FrameCanvas c)
	{
		if (c.margin > 0)
		{
			double step = Math.max(8, c.thickness * 0.62);
			double half = Math.min(step * 0.32, c.margin);
			double length = Math.max(c.width, c.height);
			int n = Math.max(1, (int) ((length - 2 * c.thickness) / step));
			double from = (length - (n - 1) * step) / 2;
			for (int i = 0; i < n; i++)
			{
				double at = from + i * step;
				double base = c.margin + c.border;
				double tall = i % 2 == 0 || c.margin < 6 ? 0 : c.margin * 0.4;
				for (int side = 0; side < 2; side++)
				{
					double tip = side == 0 ? tall : c.thickness - tall;
					double foot = side == 0 ? base : c.thickness - base;
					Shape spike = c.horizontal
						? Canvas.path(at - half, foot, at, tip, at + half, foot)
						: Canvas.path(foot, at - half, tip, at, foot, at + half);
					c.under.setColor(side == 0 ? light(c.color, 0.35) : light(c.color, 0.15));
					c.under.fill(spike);
					Shape facet = c.horizontal
						? Canvas.path(at, foot, at, tip, at + half, foot)
						: Canvas.path(foot, at, tip, at, foot, at + half);
					c.under.setColor(dark(c.color, 0.4));
					c.under.fill(facet);
				}
			}
		}
		c.fill(c.color, c.ring);
		c.raise(c.color, 0.35);
		if (c.border >= 2)
		{
			c.stroke(fade(c.accent, 0.9), 0.8, FrameCanvas.moved(c.inner, 0, 0));
		}
	}

	static void icicles(FrameCanvas c)
	{
		c.fill(c.color, c.ring);
		c.raise(c.color, 0.3);
		if (c.border < 2)
		{
			return;
		}
		// Snow settles on the top edge and drips over the bar
		Shape clip = c.g.getClip();
		c.g.clip(c.outer);
		double x = 0;
		double most = c.height * (c.horizontal ? 0.5 : 0.09);
		while (x < c.width)
		{
			double w = Math.max(2.5, c.border * (0.7 + c.random.nextDouble() * 0.9));
			double drop = c.border + most * Math.pow(c.random.nextDouble(), 2.2);
			c.fill(fade(c.accent, 0.92), Canvas.path(x, 0, x + w, 0, x + w, c.border * 0.8, x + w / 2, drop, x, c.border * 0.8));
			c.fill(new Color(255, 255, 255, 210), Canvas.path(x + w * 0.2, 0, x + w * 0.5, 0, x + w * 0.45, drop * 0.8));
			x += w;
		}
		c.fill(Color.WHITE, new Rectangle2D.Double(0, 0, c.width, c.border * 0.55));
		if (!c.horizontal)
		{
			for (double y = c.thickness; y < c.height; y += c.thickness * (0.6 + c.random.nextDouble()))
			{
				double s = c.border * 1.6;
				c.fill(fade(c.accent, 0.92), Canvas.path(0, y - s, s, y, 0, y + s * 1.6));
				c.fill(fade(c.accent, 0.92), Canvas.path(c.width, y, c.width - s, y + s, c.width, y + s * 2.4));
			}
		}
		c.g.setClip(clip);
	}

	static void gauge(FrameCanvas c)
	{
		c.fill(c.color, c.ring);
		c.raise(c.color, 0.45);
		Rectangle2D in = c.inner.getBounds2D();
		double length = c.horizontal ? in.getWidth() : in.getHeight();
		int parts = length > c.thickness * 8 ? 20 : 10;
		for (int i = 1; i < parts; i++)
		{
			boolean half = i * 2 == parts;
			double tall = c.thickness * (half ? 0.15 : i % 2 == 0 ? 0.12 : 0.08);
			tall = Math.max(half ? 3 : 2, tall);
			double at = i * length / parts;
			double w = half ? 2 : 1;
			Shape mark = c.horizontal
				? new Rectangle2D.Double(in.getX() + at - w / 2, in.getMaxY() - tall, w, tall)
				: new Rectangle2D.Double(in.getMaxX() - tall, in.getY() + at - w / 2, tall, w);
			c.fill(c.accent, mark);
		}
	}

	static void stitched(FrameCanvas c)
	{
		c.fill(c.color, c.ring);
		c.fill(dark(c.color, 0.35), FrameCanvas.both(c.ring, rim(c.inner, 0.8)));
		if (c.border >= 2)
		{
			Shape seam = shrunk(c.outer, c.border * 0.48);
			c.g.setColor(c.accent);
			float dash = Math.max(2.5f, c.border * 1.1f);
			c.g.setStroke(new BasicStroke(Math.max(1f, c.border * 0.24f), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float[]{dash, dash * 0.7f}, 0));
			c.g.draw(seam);
		}
	}

	static void glass(FrameCanvas c)
	{
		c.fill(fade(c.color, 0.55), c.ring);
		c.stroke(fade(c.accent, 0.9), 1, shrunk(c.outer, 0.5));
		Shape clip = c.g.getClip();
		// A reflection along the lit side and a faint one opposite
		c.g.clip(c.outer);
		double t = c.thickness;
		double long1 = Math.max(c.width, c.height);
		double y = Math.max(1.2, t * 0.14);
		double h = Math.max(1, t * 0.11);
		c.fill(new Color(255, 255, 255, 170), capsule(c, t * 0.5, y, long1 * 0.62 - t * 0.5, h));
		c.fill(new Color(255, 255, 255, 170), capsule(c, long1 * 0.62 + h * 2, y, t * 0.3, h));
		c.fill(new Color(255, 255, 255, 60), capsule(c, t * 0.6, t - y - h, long1 - t * 1.2, h * 0.8));
		c.g.setClip(clip);
		if (t >= 14)
		{
			// Metal collars
			double w = Math.max(3, t * 0.16);
			for (int end = 0; end < 2; end++)
			{
				double at = end == 0 ? t * 0.42 : long1 - t * 0.42 - w;
				Shape collar = FrameCanvas.both(place(c, at, 0, w, t), c.outer);
				c.g.setPaint(c.horizontal
					? new GradientPaint(0, 0, light(c.accent, 0.3), 0, (float) t, dark(c.color, 0.55))
					: new GradientPaint(0, 0, light(c.accent, 0.3), (float) t, 0, dark(c.color, 0.55)));
				c.g.fill(collar);
			}
		}
	}

	private static Shape capsule(FrameCanvas c, double x, double y, double w, double h)
	{
		return c.horizontal ? new RoundRectangle2D.Double(x, y, w, h, h, h) : new RoundRectangle2D.Double(y, x, h, w, h, h);
	}

	static void glow(FrameCanvas c)
	{
		for (int i = c.margin; i > 0; i--)
		{
			c.under.setColor(fade(c.accent, 0.12 + 0.3 * (c.margin - i) / Math.max(1, c.margin)));
			c.under.setStroke(new BasicStroke(2f * i, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			c.under.draw(c.outer);
		}
		c.fill(c.color, c.ring);
	}

	static void pixel(FrameCanvas c)
	{
		c.g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		c.fill(c.color, c.ring);
	}

	static void dashed(FrameCanvas c)
	{
		c.g.setColor(c.color);
		c.g.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{5, 3}, 0));
		c.g.draw(shrunk(c.outer, 0.5));
		if (c.thickness >= 10)
		{
			// Dimension marks at the corners
			double s = Math.min(6, c.thickness * 0.3);
			for (int i = 0; i < 4; i++)
			{
				double x = (i & 1) == 0 ? 0 : c.width;
				double y = i < 2 ? 0 : c.height;
				double dx = x == 0 ? 1 : -1;
				double dy = y == 0 ? 1 : -1;
				c.fill(c.accent, bar(x, y, dx * s, dy * 1.5));
				c.fill(c.accent, bar(x, y, dx * 1.5, dy * s));
			}
		}
	}

	private static Shape bar(double x, double y, double w, double h)
	{
		return new Rectangle2D.Double(Math.min(x, x + w), Math.min(y, y + h), Math.abs(w), Math.abs(h));
	}

	static void corners(FrameCanvas c)
	{
		double w = Math.max(1, c.border * 0.55);
		double arm = Math.max(3, c.thickness * 0.34);
		for (int i = 0; i < 4; i++)
		{
			double x = (i & 1) == 0 ? 0 : c.width;
			double y = i < 2 ? 0 : c.height;
			double dx = x == 0 ? 1 : -1;
			double dy = y == 0 ? 1 : -1;
			c.fill(c.color, bar(x, y, dx * arm, dy * w));
			c.fill(c.color, bar(x, y, dx * w, dy * arm));
		}
	}

	static void endBrackets(FrameCanvas c)
	{
		double w = Math.max(1, c.border * 0.7);
		double arm = Math.max(3, c.thickness * 0.24);
		double length = Math.max(c.width, c.height);
		for (int end = 0; end < 2; end++)
		{
			c.fill(c.color, place(c, end == 0 ? 0 : length - w, 0, w, c.thickness));
			c.fill(c.color, place(c, end == 0 ? 0 : length - arm, 0, arm, w));
			c.fill(c.color, place(c, end == 0 ? 0 : length - arm, c.thickness - w, arm, w));
		}
	}

	static void battery(FrameCanvas c)
	{
		c.fill(c.color, c.ring);
		if (c.nub > 0)
		{
			double t = c.thickness;
			double length = Math.max(c.width, c.height);
			Shape nub = new RoundRectangle2D.Double(length - c.nub - 2, t * 0.28, c.nub + 2, t * 0.44, 3, 3);
			c.under.setColor(c.accent);
			c.under.fill(c.along.createTransformedShape(nub));
		}
	}
}
