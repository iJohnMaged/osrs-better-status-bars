package com.barwright.ui;

import java.awt.Dimension;
import java.awt.Point;

/**
 * Follows one drag of a bar's edge. When the left or top edge is dragged RuneLite moves the
 * overlay by as much as the mouse asked for, but the bar may stop earlier at its smallest or
 * largest size. The difference is taken back here, so the opposite edge stays put.
 */
class EdgeDrag
{
	private final Point start;
	private final Dimension startSize;
	/** The bar was still in the starting layout when the drag began. */
	final boolean pinned;

	private final Point taken = new Point();
	private boolean left;
	private boolean top;

	EdgeDrag(Point start, Dimension startSize, boolean pinned)
	{
		this.start = new Point(start);
		this.startSize = new Dimension(startSize);
		this.pinned = pinned;
	}

	/**
	 * One step, before RuneLite moves the location for it. Which edge is dragged shows from
	 * the second step on; {@link #finish} makes up for the first.
	 */
	void step(Point location, Dimension asked, Dimension actual)
	{
		findEdges(location);
		int dx = left ? asked.width - actual.width : 0;
		int dy = top ? asked.height - actual.height : 0;
		location.translate(dx - taken.x, dy - taken.y);
		taken.setLocation(dx, dy);
	}

	void finish(Point location, Dimension actual)
	{
		findEdges(location);
		location.setLocation(
			left ? start.x + startSize.width - actual.width : start.x,
			top ? start.y + startSize.height - actual.height : start.y);
	}

	private void findEdges(Point location)
	{
		left |= location.x - taken.x != start.x;
		top |= location.y - taken.y != start.y;
	}
}
