package com.barwright.theme;

import java.util.function.Consumer;

/** What surrounds a bar. */
public enum FrameStyle
{
	/** Setting only: use the theme's own. */
	THEME("From theme", 0, 0, Frames::none),
	NONE("None", 0, 0, Frames::none),
	HAIRLINE("Hairline", 0, 1, Frames::solid),
	HEAVY("Heavy outline", 0.13, 4, Frames::solid),
	DOUBLE("Double line", 0.17, 4, Frames::doubleLine),
	INSET("Sunken", 0.1, 2, Frames::inset),
	STONE("Stone", 0.17, 6, Frames::stone),
	RIVETED("Riveted plate", 0.2, 8, Frames::riveted),
	GILDED("Gilded", 0.18, 8, Frames::gilded),
	WOODEN("Wooden", 0.2, 8, Frames::wooden),
	ROPE("Rope", 0.2, 8, Frames::rope),
	BONE("Bone", 0.16, 6, Frames::bone),
	ROOTS("Twisted roots", 0.2, 8, Frames::roots),
	SPIKED("Wrought spikes", 0.07, 3, Frames::spiked),
	ICICLES("Icicles", 0.13, 5, Frames::icicles),
	GAUGE("Gauge marks", 0.14, 5, Frames::gauge),
	STITCHED("Stitched hem", 0.17, 6, Frames::stitched),
	GLASS("Glass", 0.13, 5, Frames::glass),
	GLOW("Glow", 0.06, 2, Frames::glow),
	PIXEL("Pixel", 0.09, 4, Frames::pixel),
	DASHED("Dashed", 0, 1, Frames::dashed),
	CORNERS("Corner brackets", 0.12, 4, Frames::corners),
	END_BRACKETS("End brackets", 0.1, 3, Frames::endBrackets),
	BATTERY("Battery", 0.12, 4, Frames::battery);

	private final String label;
	private final double share;
	private final int widest;
	private final Consumer<FrameCanvas> painter;

	FrameStyle(String label, double share, int widest, Consumer<FrameCanvas> painter)
	{
		this.label = label;
		this.share = share;
		this.widest = widest;
		this.painter = painter;
	}

	/** Width of the frame itself. Thickness here and below is the bar's shorter side. */
	int border(int thickness)
	{
		if (widest == 0 || thickness < 5)
		{
			return 0;
		}
		if (this == PIXEL)
		{
			return CornerShape.pixel(thickness);
		}
		return Math.max(1, Math.min(widest, (int) Math.round(thickness * share)));
	}

	/** Room left outside the frame for a halo or spikes. */
	int margin(int thickness)
	{
		if ((this == GLOW || this == SPIKED) && thickness >= 10)
		{
			return Math.max(1, Math.min(10, Math.round(thickness * (this == SPIKED ? 0.2f : 0.15f))));
		}
		return 0;
	}

	/** Extra room after the full end. */
	int nub(int thickness)
	{
		return this == BATTERY && thickness >= 8 ? Math.max(2, Math.min(8, Math.round(thickness * 0.2f))) : 0;
	}

	/** Distance from the edge of the bar to its fill along the sides, for a bar whose shorter side is this. */
	public int inset(int thickness)
	{
		return margin(thickness) + border(thickness);
	}

	void paint(FrameCanvas canvas)
	{
		painter.accept(canvas);
	}

	@Override
	public String toString()
	{
		return label;
	}
}
