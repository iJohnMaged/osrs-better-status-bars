package com.barwright.theme;

import com.barwright.vitals.BarType;

/** The built-in looks. */
public enum Theme
{
	/** Only meaningful for a single bar: follow the main theme. */
	SAME_AS_MAIN("Same as main theme"),
	CLEAN_FLAT("Clean Flat");

	private final String label;

	Theme(String label)
	{
		this.label = label;
	}

	/** The look of one bar. SAME_AS_MAIN returns the default theme's look. */
	public BarStyle style(BarType type)
	{
		return null;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
