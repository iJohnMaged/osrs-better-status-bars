package com.barwright.vitals;

import lombok.Value;

/** Time until prayer points run out with the current prayers and gear. */
@Value
public class PrayerTime
{
	public static final PrayerTime NOT_DRAINING = new PrayerTime(false, 0, 0, false);

	boolean draining;
	/** Best estimate, moving smoothly between ticks. */
	long millis;
	/** Same estimate in whole game ticks. */
	int ticks;
	/** True once the hidden drain counter is known to within a tick or so. */
	boolean exact;
}
