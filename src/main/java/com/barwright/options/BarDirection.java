package com.barwright.options;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Orientation of a bar and the way it fills. */
@RequiredArgsConstructor
public enum BarDirection
{
	RIGHT("Horizontal, fills right", true),
	LEFT("Horizontal, fills left", true),
	HORIZONTAL_CENTRE("Horizontal, from centre", true),
	UP("Vertical, fills up", false),
	DOWN("Vertical, fills down", false),
	VERTICAL_CENTRE("Vertical, from centre", false);

	private final String label;
	@Getter
	private final boolean horizontal;

	@Override
	public String toString()
	{
		return label;
	}
}
