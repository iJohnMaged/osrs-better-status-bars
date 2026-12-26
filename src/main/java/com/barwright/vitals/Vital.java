package com.barwright.vitals;

import lombok.Value;

/** One bar's reading. */
@Value
public class Vital
{
	public static final Vital EMPTY = new Vital(0, 1, 0, false, Condition.NONE, -1);

	/** Whole number shown to the player: level, or percent for run and special. May exceed max. */
	int current;
	/** Real level, or 100. Always at least 1. */
	int max;
	/** Finest known current / max; above 1 when boosted. */
	double fraction;
	/** Prayer on, run on, special armed; for hitpoints, recently hurt. */
	boolean active;
	Condition condition;
	/** Progress to the next natural regeneration, 0 to 1, or -1 when unknown or not regenerating. */
	double regen;
}
