package com.barwright.options;

import lombok.RequiredArgsConstructor;

/** Where a bar's icon sits. Before and after are outside its frame. */
@RequiredArgsConstructor
public enum IconPosition
{
	NONE("No icon"),
	WITH_NUMBER("Beside the number"),
	BEFORE("Outside, left or above"),
	AFTER("Outside, right or below");

	private final String label;

	@Override
	public String toString()
	{
		return label;
	}
}
