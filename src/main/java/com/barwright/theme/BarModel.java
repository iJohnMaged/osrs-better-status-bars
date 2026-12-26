package com.barwright.theme;

import java.awt.Color;
import lombok.Builder;
import lombok.Value;

/** What a bar shows on one frame. Fractions are of the bar's length, already limited to 0..1. */
@Value
@Builder
public class BarModel
{
	double value;
	/** End of the hover preview; equal to value for none, lower for a loss. */
	double preview;
	/** End of the delayed part of the preview; at least preview, equal for none. */
	double previewDelayed;
	/** Share of the bar's length wasted past the cap, 0 for none; drawn as a band at the full end. */
	double wasted;
	/** 0..1 progress line to the next regeneration, or -1 for none. */
	double regen;
	Color gainColor;
	Color lossColor;
	Color wasteColor;
	Color regenColor;
	/** 0..1 strength of a warning glow over the bar. */
	double warning;
	Color warningColor;
	/** Advances animations. */
	long nowMillis;
}
