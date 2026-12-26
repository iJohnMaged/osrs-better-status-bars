package com.barwright.options;

import lombok.RequiredArgsConstructor;

/** Where bars that were never dragged are placed. */
@RequiredArgsConstructor
public enum Arrangement
{
	STACKED("Stacked"),
	SIDE_BY_SIDE("Side by side"),
	AROUND_CHARACTER("Around character");

	private final String label;

	@Override
	public String toString()
	{
		return label;
	}
}
