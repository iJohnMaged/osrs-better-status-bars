package com.barwright.ui;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Prayer;
import net.runelite.api.gameval.SpriteID;

/** The game's icon for every prayer. */
final class PrayerSprites
{
	private static final Map<Prayer, Integer> SPRITES = new EnumMap<>(Prayer.class);

	/** Prayers the game itself shows above the player. */
	private static final Set<Prayer> OVERHEAD = EnumSet.of(
		Prayer.PROTECT_FROM_MAGIC,
		Prayer.PROTECT_FROM_MISSILES,
		Prayer.PROTECT_FROM_MELEE,
		Prayer.RETRIBUTION,
		Prayer.REDEMPTION,
		Prayer.SMITE,
		Prayer.RP_DAMPEN_MAGIC,
		Prayer.RP_DAMPEN_RANGED,
		Prayer.RP_DAMPEN_MELEE,
		Prayer.RP_WRATH);

	static
	{
		SPRITES.put(Prayer.THICK_SKIN, SpriteID.Prayeron.THICK_SKIN);
		SPRITES.put(Prayer.BURST_OF_STRENGTH, SpriteID.Prayeron.BURST_OF_STRENGTH);
		SPRITES.put(Prayer.CLARITY_OF_THOUGHT, SpriteID.Prayeron.CLARITY_OF_THOUGHT);
		SPRITES.put(Prayer.SHARP_EYE, SpriteID.Prayeron.SHARP_EYE);
		SPRITES.put(Prayer.MYSTIC_WILL, SpriteID.Prayeron.MYSTIC_WILL);
		SPRITES.put(Prayer.ROCK_SKIN, SpriteID.Prayeron.ROCK_SKIN);
		SPRITES.put(Prayer.SUPERHUMAN_STRENGTH, SpriteID.Prayeron.SUPERHUMAN_STRENGTH);
		SPRITES.put(Prayer.IMPROVED_REFLEXES, SpriteID.Prayeron.IMPROVED_REFLEXES);
		SPRITES.put(Prayer.RAPID_RESTORE, SpriteID.Prayeron.RAPID_RESTORE);
		SPRITES.put(Prayer.RAPID_HEAL, SpriteID.Prayeron.RAPID_HEAL);
		SPRITES.put(Prayer.PROTECT_ITEM, SpriteID.Prayeron.PROTECT_ITEM);
		SPRITES.put(Prayer.HAWK_EYE, SpriteID.Prayeron.HAWK_EYE);
		SPRITES.put(Prayer.MYSTIC_LORE, SpriteID.Prayeron.MYSTIC_LORE);
		SPRITES.put(Prayer.STEEL_SKIN, SpriteID.Prayeron.STEEL_SKIN);
		SPRITES.put(Prayer.ULTIMATE_STRENGTH, SpriteID.Prayeron.ULTIMATE_STRENGTH);
		SPRITES.put(Prayer.INCREDIBLE_REFLEXES, SpriteID.Prayeron.INCREDIBLE_REFLEXES);
		SPRITES.put(Prayer.PROTECT_FROM_MAGIC, SpriteID.Prayeron.PROTECT_FROM_MAGIC);
		SPRITES.put(Prayer.PROTECT_FROM_MISSILES, SpriteID.Prayeron.PROTECT_FROM_MISSILES);
		SPRITES.put(Prayer.PROTECT_FROM_MELEE, SpriteID.Prayeron.PROTECT_FROM_MELEE);
		SPRITES.put(Prayer.EAGLE_EYE, SpriteID.Prayeron.EAGLE_EYE);
		SPRITES.put(Prayer.MYSTIC_MIGHT, SpriteID.Prayeron.MYSTIC_MIGHT);
		SPRITES.put(Prayer.RETRIBUTION, SpriteID.Prayeron.RETRIBUTION);
		SPRITES.put(Prayer.REDEMPTION, SpriteID.Prayeron.REDEMPTION);
		SPRITES.put(Prayer.SMITE, SpriteID.Prayeron.SMITE);
		SPRITES.put(Prayer.CHIVALRY, SpriteID.Prayeron.CHIVALRY);
		SPRITES.put(Prayer.DEADEYE, SpriteID.Prayeron.DEADEYE);
		SPRITES.put(Prayer.MYSTIC_VIGOUR, SpriteID.Prayeron.MYSTIC_VIGOUR);
		SPRITES.put(Prayer.PIETY, SpriteID.Prayeron.PIETY);
		SPRITES.put(Prayer.PRESERVE, SpriteID.Prayeron.PRESERVE);
		SPRITES.put(Prayer.RIGOUR, SpriteID.Prayeron.RIGOUR);
		SPRITES.put(Prayer.AUGURY, SpriteID.Prayeron.AUGURY);
		SPRITES.put(Prayer.ZEAL, SpriteID.Prayeron.ZEAL);
		SPRITES.put(Prayer.RP_REJUVENATION, SpriteID.IconPrayerZaros01_30x30.REJUVENATION);
		SPRITES.put(Prayer.RP_ANCIENT_STRENGTH, SpriteID.IconPrayerZaros01_30x30.ANCIENT_STRENGTH);
		SPRITES.put(Prayer.RP_ANCIENT_SIGHT, SpriteID.IconPrayerZaros01_30x30.ANCIENT_SIGHT);
		SPRITES.put(Prayer.RP_ANCIENT_WILL, SpriteID.IconPrayerZaros01_30x30.ANCIENT_WILL);
		SPRITES.put(Prayer.RP_PROTECT_ITEM, SpriteID.IconPrayerZaros01_30x30.PROTECT_ITEM);
		SPRITES.put(Prayer.RP_RUINOUS_GRACE, SpriteID.IconPrayerZaros01_30x30.RUINOUS_GRACE);
		SPRITES.put(Prayer.RP_DAMPEN_MAGIC, SpriteID.IconPrayerZaros01_30x30.DAMPEN_MAGIC);
		SPRITES.put(Prayer.RP_DAMPEN_RANGED, SpriteID.IconPrayerZaros01_30x30.DAMPEN_RANGED);
		SPRITES.put(Prayer.RP_DAMPEN_MELEE, SpriteID.IconPrayerZaros01_30x30.DAMPEN_MELEE);
		SPRITES.put(Prayer.RP_TRINITAS, SpriteID.IconPrayerZaros01_30x30.TRINITAS);
		SPRITES.put(Prayer.RP_BERSERKER, SpriteID.IconPrayerZaros01_30x30.BERSERKER);
		SPRITES.put(Prayer.RP_PURGE, SpriteID.IconPrayerZaros01_30x30.PURGE);
		SPRITES.put(Prayer.RP_METABOLISE, SpriteID.IconPrayerZaros01_30x30.METABOLISE);
		SPRITES.put(Prayer.RP_REBUKE, SpriteID.IconPrayerZaros01_30x30.REBUKE);
		SPRITES.put(Prayer.RP_VINDICATION, SpriteID.IconPrayerZaros01_30x30.VINDICATION);
		SPRITES.put(Prayer.RP_DECIMATE, SpriteID.IconPrayerZaros01_30x30.DECIMATE);
		SPRITES.put(Prayer.RP_ANNIHILATE, SpriteID.IconPrayerZaros01_30x30.ANNIHILATE);
		SPRITES.put(Prayer.RP_VAPORISE, SpriteID.IconPrayerZaros01_30x30.VAPORISE);
		SPRITES.put(Prayer.RP_FUMUS_VOW, SpriteID.IconPrayerZaros01_30x30.FUMUS_VOW);
		SPRITES.put(Prayer.RP_UMBRA_VOW, SpriteID.IconPrayerZaros01_30x30.UMBRAS_VOW);
		SPRITES.put(Prayer.RP_CRUORS_VOW, SpriteID.IconPrayerZaros01_30x30.CRUORS_VOW);
		SPRITES.put(Prayer.RP_GLACIES_VOW, SpriteID.IconPrayerZaros01_30x30.GLACIES_VOW);
		SPRITES.put(Prayer.RP_WRATH, SpriteID.IconPrayerZaros01_30x30.WRATH);
		SPRITES.put(Prayer.RP_INTENSIFY, SpriteID.IconPrayerZaros01_30x30.INTENSIFY);
	}

	private PrayerSprites()
	{
	}

	/** Sprite id, or -1 for a prayer newer than this plugin. */
	static int of(Prayer prayer)
	{
		return SPRITES.getOrDefault(prayer, -1);
	}

	static boolean isOverhead(Prayer prayer)
	{
		return OVERHEAD.contains(prayer);
	}
}
