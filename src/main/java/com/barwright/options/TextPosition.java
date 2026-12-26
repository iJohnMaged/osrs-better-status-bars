package com.barwright.options;

import lombok.RequiredArgsConstructor;

/** Where a bar's number sits. Before and after are outside the bar. */
@RequiredArgsConstructor
public enum TextPosition
{
	CENTRE("Centre"),
	START("Inside, start"),
	END("Inside, end"),
	BEFORE("Outside, left or above"),
	AFTER("Outside, right or below");

	private final String label;

	@Override
	public String toString()
	{
		return label;
	}
}
