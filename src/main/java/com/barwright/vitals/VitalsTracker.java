package com.barwright.vitals;

import java.util.Collections;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.Prayer;

/** Reads the player's vitals. Registered on the event bus by the plugin. Client thread only. */
@Singleton
public class VitalsTracker
{
	@Inject
	VitalsTracker(Client client)
	{
	}

	/** Forget everything and read the current state again. */
	public void reset()
	{
	}

	/** Never null. */
	public Vital get(BarType type)
	{
		return Vital.EMPTY;
	}

	/** Never null. */
	public PrayerTime prayerTime()
	{
		return PrayerTime.NOT_DRAINING;
	}

	/** Time left if prayer points became the given number right now. */
	public PrayerTime prayerTimeAt(int points)
	{
		return PrayerTime.NOT_DRAINING;
	}

	/** Prayers that are on, in prayer book order. Never null; unmodifiable. */
	public List<Prayer> activePrayers()
	{
		return Collections.emptyList();
	}
}
