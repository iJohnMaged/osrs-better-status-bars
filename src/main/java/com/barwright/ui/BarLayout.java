package com.barwright.ui;

import com.barwright.BarSettings;
import com.barwright.options.IconPosition;
import com.barwright.options.TextMode;
import com.barwright.options.TextPosition;
import com.barwright.options.TimeFormat;
import com.barwright.options.TimePosition;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Rectangle;

/**
 * Where the parts of one bar go. From the bar outward on either side: icon, number, time.
 * Room for text outside the bar is fixed by the widest text expected, so the bar does not
 * move when a number gains a digit.
 */
class BarLayout
{
	static final int GAP = 4;
	/** Between an icon and the number it belongs to. */
	static final int NUMBER_ICON_GAP = 3;
	private static final int MIN_ICON = 12;
	private static final int MAX_ICON = 40;

	private final boolean horizontal;
	/** Whole overlay. */
	final Dimension size;
	final Rectangle bar;
	/** Null without an icon. */
	final Rectangle icon;
	/** Size of an icon drawn as part of the number, or 0. */
	final int numberIcon;
	/** Room for the number, with its icon, or null when it is inside the bar or off. */
	final Rectangle number;
	/** Room for prayer time, or null when it is inside the bar, joined to the number or off. */
	final Rectangle time;
	final boolean numberBefore;
	final boolean timeBefore;

	/** @param timePosition null when this bar shows no time */
	BarLayout(BarSettings settings, TimePosition timePosition, TimeFormat timeFormat, FontMetrics metrics,
		int length, int thickness)
	{
		horizontal = settings.getDirection().isHorizontal();

		boolean iconOutside = settings.getIcon() == IconPosition.BEFORE || settings.getIcon() == IconPosition.AFTER;
		int iconSize = iconOutside ? Math.max(MIN_ICON, Math.min(MAX_ICON, thickness)) : 0;
		boolean iconBefore = settings.getIcon() == IconPosition.BEFORE;

		boolean outside = settings.getTextPosition() == TextPosition.BEFORE || settings.getTextPosition() == TextPosition.AFTER;
		boolean hasNumber = outside && settings.getText() != TextMode.NONE;
		boolean joined = timePosition == TimePosition.WITH_NUMBER && outside;
		numberBefore = settings.getTextPosition() == TextPosition.BEFORE;
		boolean hasTime = joined || timePosition == TimePosition.BEFORE || timePosition == TimePosition.AFTER;
		timeBefore = joined ? numberBefore : timePosition == TimePosition.BEFORE;

		int textHeight = metrics.getHeight();
		// Clear of the frame, and not towering over the number in a thick bar
		numberIcon = settings.getIcon() == IconPosition.WITH_NUMBER
			? Math.max(MIN_ICON, Math.min(textHeight * 3 / 2, thickness - 4)) : 0;
		int numberHeight = Math.max(textHeight, numberIcon);
		int numberWidth = hasNumber ? metrics.stringWidth(BarText.widestNumber(settings.getText()))
			+ (numberIcon == 0 ? 0 : numberIcon + NUMBER_ICON_GAP) : 0;
		int timeWidth = hasTime ? metrics.stringWidth(BarText.widestTime(timeFormat)) : 0;

		int numberRoom = !hasNumber ? 0 : horizontal ? numberWidth : numberHeight;
		int timeRoom = !hasTime ? 0 : horizontal ? timeWidth : textHeight;

		int before = room(iconBefore ? iconSize : 0) + room(numberBefore ? numberRoom : 0) + room(timeBefore ? timeRoom : 0);
		int after = room(iconBefore ? 0 : iconSize) + room(numberBefore ? 0 : numberRoom) + room(timeBefore ? 0 : timeRoom);

		int cross = Math.max(thickness, iconSize);
		if (horizontal)
		{
			cross = Math.max(cross, hasNumber ? numberHeight : hasTime ? textHeight : 0);
		}
		else
		{
			cross = Math.max(cross, Math.max(numberWidth, timeWidth));
		}

		int total = before + length + after;
		size = horizontal ? new Dimension(total, cross) : new Dimension(cross, total);
		bar = part(before, length, thickness, cross);

		int[] edge = {before, before + length};
		icon = iconSize == 0 ? null : outward(edge, iconBefore, iconSize, iconSize, cross);
		number = hasNumber ? outward(edge, numberBefore, numberRoom, horizontal ? numberHeight : cross, cross) : null;
		time = hasTime ? outward(edge, timeBefore, timeRoom, horizontal ? textHeight : cross, cross) : null;
	}

	private static int room(int part)
	{
		return part == 0 ? 0 : part + GAP;
	}

	private Rectangle outward(int[] edge, boolean before, int along, int across, int cross)
	{
		if (before)
		{
			edge[0] -= GAP + along;
			return part(edge[0], along, across, cross);
		}
		Rectangle r = part(edge[1] + GAP, along, across, cross);
		edge[1] += GAP + along;
		return r;
	}

	private Rectangle part(int start, int along, int across, int cross)
	{
		int offset = (cross - across) / 2;
		return horizontal ? new Rectangle(start, offset, along, across) : new Rectangle(offset, start, across, along);
	}

	/**
	 * Bar length and thickness (as width and height) after the overlay was dragged from its
	 * normal size to a new one.
	 */
	Dimension resized(Dimension target, BarSettings settings)
	{
		int dw = target.width - size.width;
		int dh = target.height - size.height;
		int length = settings.getLength() + (horizontal ? dw : dh);
		int thickness = settings.getThickness() + (horizontal ? dh : dw);
		return new Dimension(clamp(length, 20, 1500), clamp(thickness, 3, 300));
	}

	private static int clamp(int v, int min, int max)
	{
		return Math.max(min, Math.min(max, v));
	}
}
