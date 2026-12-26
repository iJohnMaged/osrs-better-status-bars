package com.barwright.vitals;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BarType
{
	HITPOINTS("Hitpoints", "hp"),
	PRAYER("Prayer", "prayer"),
	RUN_ENERGY("Run energy", "run"),
	SPECIAL_ATTACK("Special attack", "spec");

	private final String label;
	/** Start of every config key of this bar. */
	private final String keyPrefix;
}
