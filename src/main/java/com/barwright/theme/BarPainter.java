package com.barwright.theme;

import com.barwright.options.BarDirection;
import java.awt.Graphics2D;

/**
 * Paints bars from a style. One instance per bar: it caches the expensive layers and redraws
 * them only when style, size or direction change.
 */
public class BarPainter
{
	/** Paints at 0,0. Width and height include the frame. */
	public void paint(Graphics2D g, BarStyle style, BarModel model, BarDirection direction, int width, int height)
	{
	}
}
