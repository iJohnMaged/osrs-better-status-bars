package com.barwright.options;

import lombok.RequiredArgsConstructor;

/** How prayer time left is written. */
@RequiredArgsConstructor
public enum TimeFormat
{
	CLOCK("1:23"),
	SECONDS("83s"),
	PRECISE("83.4s"),
	TICKS("139 ticks");

	private final String label;

	@Override
	public String toString()
	{
		return label;
	}
}
