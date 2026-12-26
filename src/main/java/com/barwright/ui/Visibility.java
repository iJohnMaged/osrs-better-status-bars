package com.barwright.ui;

import com.barwright.options.ShowWhen;
import com.barwright.vitals.Vital;

/** Decides when a bar shows, keeping it up for a while after it stops being needed. */
class Visibility
{
	private boolean seen;
	private long lastNeeded;

	/** @param low running low, by level or by prayer time */
	static boolean needed(ShowWhen when, Vital vital, boolean low)
	{
		boolean notFull = vital.getFraction() < 1;
		switch (when)
		{
			case NOT_FULL:
				return notFull;
			case ACTIVE:
				return vital.isActive();
			case NOT_FULL_OR_ACTIVE:
				return notFull || vital.isActive();
			case LOW:
				return low;
			default:
				return true;
		}
	}

	static boolean low(int thresholdPercent, Vital vital)
	{
		return thresholdPercent > 0 && vital.getFraction() * 100 <= thresholdPercent;
	}

	boolean visible(boolean needed, long nowMillis, int delaySeconds)
	{
		if (needed)
		{
			seen = true;
			lastNeeded = nowMillis;
			return true;
		}
		return seen && nowMillis - lastNeeded < delaySeconds * 1000L;
	}
}
