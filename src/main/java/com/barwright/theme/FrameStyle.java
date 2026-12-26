package com.barwright.theme;

/** What surrounds a bar. */
public enum FrameStyle
{
	/** Setting only: use the theme's own. */
	THEME("From theme"),
	PLAIN("Plain");

	private final String label;

	FrameStyle(String label)
	{
		this.label = label;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
