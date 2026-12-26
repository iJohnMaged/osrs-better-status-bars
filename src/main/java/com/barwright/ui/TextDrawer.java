package com.barwright.ui;

import com.barwright.theme.BarStyle;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import javax.annotation.Nullable;

/** Outlined text placed inside rectangles. */
final class TextDrawer
{
	enum Align
	{
		LEFT,
		CENTRE,
		RIGHT
	}

	private TextDrawer()
	{
	}

	static FontMetrics metrics(Font font)
	{
		Graphics2D g = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		try
		{
			return g.getFontMetrics(font);
		}
		finally
		{
			g.dispose();
		}
	}

	/** Vertically centred; text wider than the room runs over evenly or away from the bar. */
	static void draw(Graphics2D g, String text, Rectangle room, Align align, BarStyle style)
	{
		FontMetrics metrics = g.getFontMetrics();
		int width = metrics.stringWidth(text);
		int x = room.x;
		if (align == Align.CENTRE)
		{
			x += (room.width - width) / 2;
		}
		else if (align == Align.RIGHT)
		{
			x += room.width - width;
		}
		int y = room.y + (room.height - metrics.getHeight()) / 2 + metrics.getAscent();
		draw(g, text, x, y, style.getTextColor(), style.getTextOutline());
	}

	static void draw(Graphics2D g, String text, int x, int y, Color color, @Nullable Color outline)
	{
		if (outline != null && outline.getAlpha() > 0)
		{
			g.setColor(outline);
			g.drawString(text, x - 1, y);
			g.drawString(text, x + 1, y);
			g.drawString(text, x, y - 1);
			g.drawString(text, x, y + 1);
		}
		g.setColor(color);
		g.drawString(text, x, y);
	}
}
