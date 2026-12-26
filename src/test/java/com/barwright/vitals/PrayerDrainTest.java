package com.barwright.vitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Prayer;
import net.runelite.api.gameval.VarbitID;
import org.junit.Test;

public class PrayerDrainTest
{
	private final Map<Integer, Integer> varbits = new HashMap<>();

	private List<Prayer> active()
	{
		return PrayerDrain.active(id -> varbits.getOrDefault(id, 0));
	}

	@Test
	public void everyPrayerDrains()
	{
		for (Prayer prayer : Prayer.values())
		{
			assertTrue(prayer + " has no drain effect", PrayerDrain.effect(prayer) > 0);
			assertTrue(prayer + " is not watched", PrayerDrain.concerns(prayer.getVarbit()));
		}
	}

	@Test
	public void spotCheckedEffects()
	{
		assertEquals(1, PrayerDrain.effect(Prayer.THICK_SKIN));
		assertEquals(12, PrayerDrain.effect(Prayer.PROTECT_FROM_MELEE));
		assertEquals(12, PrayerDrain.effect(Prayer.CHIVALRY));
		assertEquals(18, PrayerDrain.effect(Prayer.SMITE));
		assertEquals(24, PrayerDrain.effect(Prayer.PIETY));
		assertEquals(36, PrayerDrain.effect(Arrays.asList(Prayer.PIETY, Prayer.PROTECT_FROM_MAGIC)));
		assertEquals(0, PrayerDrain.effect(Collections.emptyList()));
	}

	@Test
	public void upgradedPrayersReplaceTheOldOnes()
	{
		for (Prayer prayer : Arrays.asList(Prayer.EAGLE_EYE, Prayer.DEADEYE, Prayer.MYSTIC_MIGHT,
			Prayer.MYSTIC_VIGOUR, Prayer.PIETY, Prayer.ZEAL))
		{
			varbits.put(prayer.getVarbit(), 1);
		}
		assertEquals(Arrays.asList(Prayer.EAGLE_EYE, Prayer.MYSTIC_MIGHT, Prayer.PIETY), active());

		varbits.put(VarbitID.PRAYER_DEADEYE_UNLOCKED, 1);
		varbits.put(VarbitID.PRAYER_MYSTIC_VIGOUR_UNLOCKED, 1);
		varbits.put(VarbitID.PRAYER_ZEAL_UNLOCKED, 1);
		assertEquals(Arrays.asList(Prayer.DEADEYE, Prayer.MYSTIC_VIGOUR, Prayer.ZEAL), active());

		// Last Man Standing: old range and magic prayers, but zeal for everyone
		varbits.put(VarbitID.BR_INGAME, 1);
		varbits.put(VarbitID.PRAYER_ZEAL_UNLOCKED, 0);
		assertEquals(Arrays.asList(Prayer.EAGLE_EYE, Prayer.MYSTIC_MIGHT, Prayer.ZEAL), active());
	}
}
