package com.barwright.options;

import lombok.RequiredArgsConstructor;

/** What number a bar shows. */
@RequiredArgsConstructor
public enum TextMode
{
	NONE("Nothing"),
	CURRENT("Current"),
	CURRENT_AND_MAX("Current / max"),
	PERCENT("Percent"),
	MISSING("Missing");

	private final String label;

	@Override
	public String toString()
	{
		return label;
	}
}
