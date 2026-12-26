package com.barwright.options;

import lombok.RequiredArgsConstructor;

/** Where a bar's icon sits, outside its frame. */
@RequiredArgsConstructor
public enum IconPosition
{
	NONE("No icon"),
	BEFORE("Left or above"),
	AFTER("Right or below");

	private final String label;

	@Override
	public String toString()
	{
		return label;
	}
}
