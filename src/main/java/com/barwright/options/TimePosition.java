package com.barwright.options;

import lombok.RequiredArgsConstructor;

/** Where prayer time left is drawn. */
@RequiredArgsConstructor
public enum TimePosition
{
	WITH_NUMBER("After the number"),
	CENTRE("Centre of bar"),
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
