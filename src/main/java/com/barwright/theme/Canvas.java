package com.barwright.theme;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.Random;

/**
 * Where a fill paints. The bar always fills towards positive x here, whatever its direction on
 * screen; y runs across it, with the lit side at 0.
 */
final class Canvas
{
	final Graphics2D g;
	final double length;
	final double thickness;
	final Color color;
	final Color accent;
	/** Turns something upright on screen into this space, whatever way the bar runs. */
	final AffineTransform upright;
	/** Same sequence every time, so a repaint looks the same. */
	final Random random = new Random(42);

	Canvas(Graphics2D g, double length, double thickness, Color color, Color accent, AffineTransform upright)
	{
		this.g = g;
		this.length = length;
		this.thickness = thickness;
		this.color = color;
		this.accent = accent;
		this.upright = upright;
	}

	void smooth(boolean on)
	{
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
			on ? RenderingHints.VALUE_ANTIALIAS_ON : RenderingHints.VALUE_ANTIALIAS_OFF);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
	}

	void rect(Color c, double x, double y, double w, double h)
	{
		g.setColor(c);
		g.fill(new Rectangle2D.Double(x, y, w, h));
	}

	void flood(Color c)
	{
		rect(c, 0, 0, length, thickness);
	}

	/** Colour change across the bar. */
	void shade(Color near, Color far, double y, double h)
	{
		g.setPaint(new GradientPaint(0, (float) y, near, 0, (float) (y + h), far));
		g.fill(new Rectangle2D.Double(0, y, length, h));
	}

	void line(Color c, double width, double x1, double y1, double x2, double y2)
	{
		g.setColor(c);
		g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(new Line2D.Double(x1, y1, x2, y2));
	}

	void stroke(Color c, double width, Shape s)
	{
		g.setColor(c);
		g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(s);
	}

	void dot(Color c, double cx, double cy, double r)
	{
		g.setColor(c);
		g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
	}

	void polygon(Color c, double... xy)
	{
		g.setColor(c);
		g.fill(path(xy));
	}

	static Path2D path(double... xy)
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

	double between(double min, double max)
	{
		return min + random.nextDouble() * (max - min);
	}

	static double limit(double v, double min, double max)
	{
		return Math.max(min, Math.min(max, v));
	}
}
