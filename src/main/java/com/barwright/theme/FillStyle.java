package com.barwright.theme;

/** How the filled part of a bar is painted. */
public enum FillStyle
{
	/** Setting only: use the theme's own. */
	THEME("From theme"),
	PLAIN("Plain");

	private final String label;

	FillStyle(String label)
	{
		this.label = label;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
