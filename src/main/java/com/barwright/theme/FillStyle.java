package com.barwright.theme;

import java.util.function.Consumer;

/** How the filled part of a bar is painted. */
public enum FillStyle
{
	/** Setting only: use the theme's own. */
	THEME("From theme", Fills::flat),
	FLAT("Flat", Fills::flat),
	GRADIENT("Gradient", Fills::gradient),
	GLOSS("Gloss", Fills::gloss),
	CHISELLED("Chiselled", Fills::chiselled),
	GEM("Cut gem", Fills::gem),
	FACETS("Crystal facets", Fills::facets),
	BRUSHED("Brushed metal", Fills::brushed),
	GLYPHS("Engraved glyphs", Fills::glyphs),
	SCALES("Scales", Fills::scales),
	LIQUID("Liquid", Fills::liquid, Motion.BUBBLES),
	MOLTEN("Molten", Fills::molten, Motion.EMBERS),
	SMOKE("Smoke", Fills::smoke, Motion.DRIFT),
	STARRY("Night sky", Fills::starry, Motion.TWINKLE),
	NEON("Neon", Fills::neon, Motion.PULSE),
	SCANLINES("Scanlines", Fills::scanlines, Motion.SWEEP),
	CIRCUIT("Circuit", Fills::circuit, Motion.PULSE),
	STRIPES("Diagonal stripes", Fills::stripes),
	TWIST("Twist", Fills::twist),
	CHEVRONS("Chevrons", Fills::chevrons),
	BANDS("Carved bands", Fills::bands),
	WOVEN("Woven", Fills::woven),
	WOOD("Painted wood", Fills::wood),
	TILES("Mosaic", Fills::tiles),
	HONEYCOMB("Honeycomb", Fills::honeycomb),
	PANES("Stained glass", Fills::panes),
	CRACKED("Cracked", Fills::cracked),
	HATCHED("Ink hatching", Fills::hatched),
	CROSSHATCHED("Crosshatch", Fills::crosshatched),
	HALFTONE("Halftone dots", Fills::halftone),
	WASH("Watercolour", Fills::wash),
	PIXELS("Pixel", Fills::pixels),
	DITHERED("Dithered pixel", Fills::dithered),
	SEGMENTS("Segments", Fills::segments, true),
	SLANTED_SEGMENTS("Slanted segments", Fills::slantedSegments, true),
	COLUMNS("Columns", Fills::columns, true),
	LAMPS("Lamps", Fills::lamps, true),
	BEADS("Beads", Fills::beads, true),
	HASHES("Hash marks", Fills::hashes, true),
	HEARTS("Hearts", Fills::hearts, true),
	STARS("Stars", Fills::stars, true),
	FEATHERS("Feathers", Fills::feathers, true),
	BOLTS("Bolts", Fills::bolts, true),
	RULE("Thin line", Fills::rule, true);

	private final String label;
	private final Consumer<Canvas> painter;
	private final Motion motion;
	private final boolean pieces;

	FillStyle(String label, Consumer<Canvas> painter)
	{
		this(label, painter, Motion.NONE, false);
	}

	FillStyle(String label, Consumer<Canvas> painter, Motion motion)
	{
		this(label, painter, motion, false);
	}

	FillStyle(String label, Consumer<Canvas> painter, boolean pieces)
	{
		this(label, painter, Motion.NONE, pieces);
	}

	FillStyle(String label, Consumer<Canvas> painter, Motion motion, boolean pieces)
	{
		this.label = label;
		this.painter = painter;
		this.motion = motion;
		this.pieces = pieces;
	}

	void paint(Canvas canvas)
	{
		painter.accept(canvas);
	}

	Motion motion()
	{
		return motion;
	}

	/** Made of separate pieces, so the empty part shows the unlit ones rather than a plain plate. */
	boolean isPieces()
	{
		return pieces;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
