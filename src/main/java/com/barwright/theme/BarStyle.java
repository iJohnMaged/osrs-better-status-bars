package com.barwright.theme;

import java.awt.Color;
import java.awt.Font;
import lombok.Builder;
import lombok.Value;

/** Everything needed to paint one bar. Immutable, so painters can cache by it. */
@Value
@Builder(toBuilder = true)
public class BarStyle
{
	FillStyle fill;
	FrameStyle frame;
	CornerShape shape;
	/** Main colour of the filled part. */
	Color color;
	/** Second colour: gradient end, pattern or highlight, depending on the fill. */
	Color accent;
	/** Behind the empty part. */
	Color background;
	Color frameColor;
	Color frameAccent;
	Color textColor;
	Color textOutline;
	/** Null: the RuneScape small font. */
	Font font;
	/** No moving effects when false. */
	boolean animated;
}
