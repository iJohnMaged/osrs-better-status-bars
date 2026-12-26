package com.barwright.vitals;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Prayer;
import net.runelite.api.gameval.VarbitID;

/**
 * How fast each prayer drains, and which prayers are on. Varbits are read through a function,
 * so the same code answers for the server's view and for the client's.
 */
final class PrayerDrain
{
	private static final Prayer[] PRAYERS = Prayer.values();
	private static final Set<Integer> VARBITS = new HashSet<>();

	static
	{
		for (Prayer prayer : PRAYERS)
		{
			VARBITS.add(prayer.getVarbit());
		}
		VARBITS.add(VarbitID.PRAYER_DEADEYE_UNLOCKED);
		VARBITS.add(VarbitID.PRAYER_MYSTIC_VIGOUR_UNLOCKED);
		VARBITS.add(VarbitID.PRAYER_ZEAL_UNLOCKED);
		VARBITS.add(VarbitID.BR_INGAME);
	}

	private PrayerDrain()
	{
	}

	/** Whether a change of this varbit can change which prayers are on. */
	static boolean concerns(int varbit)
	{
		return VARBITS.contains(varbit);
	}

	/** Prayers that are on, in prayer book order; unmodifiable. */
	static List<Prayer> active(IntUnaryOperator varbits)
	{
		List<Prayer> active = new ArrayList<>(4);
		for (Prayer prayer : PRAYERS)
		{
			if (varbits.applyAsInt(prayer.getVarbit()) == 1 && available(prayer, varbits))
			{
				active.add(prayer);
			}
		}
		return Collections.unmodifiableList(active);
	}

	/** What the drain counter gains each tick with these prayers on. */
	static int effect(List<Prayer> prayers)
	{
		int sum = 0;
		for (Prayer prayer : prayers)
		{
			sum += effect(prayer);
		}
		return sum;
	}

	/** Upgraded prayers share a slot with the one they replace; only one of the pair can be on. */
	private static boolean available(Prayer prayer, IntUnaryOperator varbits)
	{
		switch (prayer)
		{
			case DEADEYE:
				return hasDeadeye(varbits);
			case EAGLE_EYE:
				return !hasDeadeye(varbits);
			case MYSTIC_VIGOUR:
				return hasVigour(varbits);
			case MYSTIC_MIGHT:
				return !hasVigour(varbits);
			case ZEAL:
				return hasZeal(varbits);
			case PIETY:
				return !hasZeal(varbits);
			default:
				return true;
		}
	}

	private static boolean hasDeadeye(IntUnaryOperator varbits)
	{
		return varbits.applyAsInt(VarbitID.PRAYER_DEADEYE_UNLOCKED) != 0 && !inLastManStanding(varbits);
	}

	private static boolean hasVigour(IntUnaryOperator varbits)
	{
		return varbits.applyAsInt(VarbitID.PRAYER_MYSTIC_VIGOUR_UNLOCKED) != 0 && !inLastManStanding(varbits);
	}

	private static boolean hasZeal(IntUnaryOperator varbits)
	{
		return varbits.applyAsInt(VarbitID.PRAYER_ZEAL_UNLOCKED) != 0 || inLastManStanding(varbits);
	}

	static boolean inLastManStanding(IntUnaryOperator varbits)
	{
		return varbits.applyAsInt(VarbitID.BR_INGAME) != 0;
	}

	/** Drain effect of one prayer, from the wiki's prayer table. 0 for a prayer added after this was written. */
	static int effect(Prayer prayer)
	{
		switch (prayer)
		{
			case THICK_SKIN:
			case BURST_OF_STRENGTH:
			case CLARITY_OF_THOUGHT:
			case SHARP_EYE:
			case MYSTIC_WILL:
			case RAPID_RESTORE:
			case RP_RUINOUS_GRACE:
				return 1;
			case RAPID_HEAL:
			case PROTECT_ITEM:
			case PRESERVE:
			case RP_BERSERKER:
				return 2;
			case RETRIBUTION:
			case RP_WRATH:
				return 3;
			case RP_REJUVENATION:
				return 4;
			case ROCK_SKIN:
			case SUPERHUMAN_STRENGTH:
			case IMPROVED_REFLEXES:
			case HAWK_EYE:
			case MYSTIC_LORE:
			case REDEMPTION:
				return 6;
			case RP_VINDICATION:
				return 9;
			case STEEL_SKIN:
			case ULTIMATE_STRENGTH:
			case INCREDIBLE_REFLEXES:
			case PROTECT_FROM_MAGIC:
			case PROTECT_FROM_MISSILES:
			case PROTECT_FROM_MELEE:
			case EAGLE_EYE:
			case MYSTIC_MIGHT:
			case DEADEYE:
			case MYSTIC_VIGOUR:
			case CHIVALRY:
			case RP_METABOLISE:
			case RP_REBUKE:
				return 12;
			case RP_DAMPEN_MAGIC:
			case RP_DAMPEN_RANGED:
			case RP_DAMPEN_MELEE:
			case RP_FUMUS_VOW:
			case RP_UMBRA_VOW:
			case RP_CRUORS_VOW:
			case RP_GLACIES_VOW:
				return 14;
			case SMITE:
			case RP_ANCIENT_STRENGTH:
			case RP_ANCIENT_SIGHT:
			case RP_ANCIENT_WILL:
			case RP_PROTECT_ITEM:
			case RP_PURGE:
				return 18;
			case RP_TRINITAS:
				return 22;
			case PIETY:
			case ZEAL:
			case RIGOUR:
			case AUGURY:
				return 24;
			case RP_DECIMATE:
			case RP_ANNIHILATE:
			case RP_VAPORISE:
			case RP_INTENSIFY:
				return 28;
			default:
				return 0;
		}
	}
}
