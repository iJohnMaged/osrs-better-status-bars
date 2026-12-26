package com.barwright.theme;

/** Outline of a bar. */
public enum CornerShape
{
	/** Setting only: use the theme's own. */
	THEME("From theme"),
	PLAIN("Plain");

	private final String label;

	CornerShape(String label)
	{
		this.label = label;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
