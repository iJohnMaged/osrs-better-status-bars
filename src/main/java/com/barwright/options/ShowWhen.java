package com.barwright.options;

import lombok.RequiredArgsConstructor;

/** When a bar is visible. */
@RequiredArgsConstructor
public enum ShowWhen
{
	ALWAYS("Always"),
	NOT_FULL("Not full"),
	ACTIVE("In use"),
	NOT_FULL_OR_ACTIVE("Not full or in use"),
	LOW("Low only");

	private final String label;

	@Override
	public String toString()
	{
		return label;
	}
}
