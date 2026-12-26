package com.barwright.vitals;

import com.google.common.collect.ImmutableSet;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.HitsplatID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.api.Prayer;
import net.runelite.api.Skill;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.InteractingChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;

/** Reads the player's vitals. Registered on the event bus by the plugin. Client thread only. */
@Singleton
public class VitalsTracker
{
	static final int FULL_SPECIAL = 1000;
	private static final int LMS_LEVEL = 99;
	private static final int SPECIAL_REGEN = 100;
	private static final int SPECIAL_REGEN_TICKS = 50;
	private static final int HITPOINT_REGEN_TICKS = 100;
	private static final int VENOM_THRESHOLD = 1_000_000;
	/** About ten seconds. */
	static final int HURT_TICKS = 17;

	/** Capes that heal one extra hitpoint a minute, on their own timer. */
	private static final Set<Integer> HITPOINTS_CAPES = ImmutableSet.of(
		ItemID.SKILLCAPE_HITPOINTS,
		ItemID.SKILLCAPE_HITPOINTS_TRIMMED,
		ItemID.SKILLCAPE_MAX,
		ItemID.SKILLCAPE_MAX_WORN,
		ItemID.SKILLCAPE_MAX_ANMA,
		ItemID.SKILLCAPE_MAX_ARDY,
		ItemID.SKILLCAPE_MAX_MYTHICAL,
		ItemID.SKILLCAPE_MAX_ZAROS,
		ItemID.SKILLCAPE_MAX_FIRECAPE,
		ItemID.SKILLCAPE_MAX_FIRECAPE_TROUVER,
		ItemID.SKILLCAPE_MAX_INFERNALCAPE,
		ItemID.SKILLCAPE_MAX_INFERNALCAPE_TROUVER,
		ItemID.SKILLCAPE_MAX_SARADOMIN,
		ItemID.SKILLCAPE_MAX_ZAMORAK,
		ItemID.SKILLCAPE_MAX_GUTHIX,
		ItemID.SKILLCAPE_MAX_SARADOMIN2,
		ItemID.SKILLCAPE_MAX_ZAMORAK2,
		ItemID.SKILLCAPE_MAX_GUTHIX2,
		ItemID.SKILLCAPE_MAX_SARADOMIN2_TROUVER,
		ItemID.SKILLCAPE_MAX_ZAMORAK2_TROUVER,
		ItemID.SKILLCAPE_MAX_GUTHIX2_TROUVER,
		ItemID.SKILLCAPE_MAX_ASSEMBLER,
		ItemID.SKILLCAPE_MAX_ASSEMBLER_TROUVER,
		ItemID.SKILLCAPE_MAX_ASSEMBLER_MASORI,
		ItemID.SKILLCAPE_MAX_ASSEMBLER_MASORI_TROUVER,
		ItemID.SKILLCAPE_MAX_DIZANAS,
		ItemID.SKILLCAPE_MAX_DIZANAS_TROUVER);

	/** Hitsplats that are not lost hitpoints. */
	private static final Set<Integer> HARMLESS_HITSPLATS = ImmutableSet.of(
		HitsplatID.HEAL,
		HitsplatID.DISEASE,
		HitsplatID.DISEASE_BLOCKED,
		HitsplatID.CYAN_UP,
		HitsplatID.CYAN_DOWN,
		HitsplatID.CORRUPTION,
		HitsplatID.PRAYER_DRAIN,
		HitsplatID.SANITY_DRAIN,
		HitsplatID.SANITY_RESTORE,
		HitsplatID.DOOM);

	private final Client client;
	private final ItemManager itemManager;
	private final LongSupplier nanoTime;

	private final PrayerClock clock = new PrayerClock();
	private final RegenTimer hitpointRegen = new RegenTimer();
	private final RegenTimer capeRegen = new RegenTimer();
	private final RegenTimer specialRegen = new RegenTimer();

	private List<Prayer> prayers = Collections.emptyList();
	private int drainEffect;
	private int prayerBonus;
	private boolean inventoryChanged;

	/** Game cycle in which all prayers were seen off, or -1. */
	private int allOffCycle = -1;
	private boolean flicked;

	private boolean lightbearer;
	private boolean hitpointsCape;
	private boolean regenBracelet;

	private int lastHitpoints = -1;
	private int lastSpecial = -1;
	private int ticksSinceHurt = HURT_TICKS;
	private boolean fought;
	private long lastCombatNanos;
	private long tickNanos;

	@Inject
	VitalsTracker(Client client, ItemManager itemManager)
	{
		this(client, itemManager, System::nanoTime);
	}

	VitalsTracker(Client client, ItemManager itemManager, LongSupplier nanoTime)
	{
		this.client = client;
		this.itemManager = itemManager;
		this.nanoTime = nanoTime;
	}

	/** Forget everything and read the current state again. */
	public void reset()
	{
		forget();
		hitpointRegen.forget();
		specialRegen.forget();
		capeRegen.forget();
		readEquipment(client.getItemContainer(InventoryID.WORN));
		// Capes and rings already worn say nothing about their timers
		capeRegen.forget();
		readPrayers();
		allOffCycle = -1;
	}

	private void forget()
	{
		clock.reset();
		prayers = Collections.emptyList();
		drainEffect = 0;
		lastHitpoints = -1;
		lastSpecial = -1;
		ticksSinceHurt = HURT_TICKS;
		fought = false;
		flicked = false;
		allOffCycle = -1;
		inventoryChanged = false;
	}

	/** Never null. */
	public Vital get(BarType type)
	{
		switch (type)
		{
			case HITPOINTS:
				return hitpoints();
			case PRAYER:
				return level(Skill.PRAYER, !prayers.isEmpty(), Condition.NONE, -1);
			case RUN_ENERGY:
				int energy = client.getEnergy();
				return new Vital(energy / 100, 100, energy / 10_000d,
					client.getVarpValue(VarPlayerID.OPTION_RUN) == 1,
					client.getVarbitValue(VarbitID.STAMINA_ACTIVE) != 0 ? Condition.STAMINA : Condition.NONE, -1);
			case SPECIAL_ATTACK:
				int special = client.getVarpValue(VarPlayerID.SA_ENERGY);
				return new Vital(special / 10, 100, special / (double) FULL_SPECIAL,
					client.getVarpValue(VarPlayerID.SA_ATTACK) == 1, Condition.NONE,
					special >= FULL_SPECIAL ? -1 : specialRegen.progress(specialPeriod(), partOfTick()));
			default:
				return Vital.EMPTY;
		}
	}

	private Vital hitpoints()
	{
		double regen = -1;
		if (client.getBoostedSkillLevel(Skill.HITPOINTS) < maxLevel(Skill.HITPOINTS))
		{
			double part = partOfTick();
			regen = hitpointRegen.progress(hitpointPeriod(), part);
			if (hitpointsCape && !prayers.contains(Prayer.RAPID_HEAL))
			{
				// Whichever of the two heals first
				regen = Math.max(regen, capeRegen.progress(HITPOINT_REGEN_TICKS, part));
			}
		}
		return level(Skill.HITPOINTS, ticksSinceHurt < HURT_TICKS, hitpointsCondition(), regen);
	}

	private Vital level(Skill skill, boolean active, Condition condition, double regen)
	{
		int current = client.getBoostedSkillLevel(skill);
		int max = maxLevel(skill);
		return new Vital(current, max, current / (double) max, active, condition, regen);
	}

	private int maxLevel(Skill skill)
	{
		return maxLevel(client, skill);
	}

	/** Last Man Standing plays with level 99 whatever the account has. */
	static int maxLevel(Client client, Skill skill)
	{
		return PrayerDrain.inLastManStanding(client::getVarbitValue) ? LMS_LEVEL : Math.max(1, client.getRealSkillLevel(skill));
	}

	private Condition hitpointsCondition()
	{
		int poison = client.getVarpValue(VarPlayerID.POISON);
		if (poison >= VENOM_THRESHOLD)
		{
			return Condition.VENOM;
		}
		if (poison > 0)
		{
			return Condition.POISON;
		}
		return client.getVarpValue(VarPlayerID.DISEASE) > 0 ? Condition.DISEASE : Condition.NONE;
	}

	/** Never null. */
	public PrayerTime prayerTime()
	{
		return clock.time(drainEffect, nanoTime.getAsLong());
	}

	/** Time left if prayer points became the given number right now. */
	public PrayerTime prayerTimeAt(int points)
	{
		return clock.timeAt(points, drainEffect, nanoTime.getAsLong());
	}

	/** Whether the player had a monster targeted, or dealt or took a hit, blocked ones included, in the last seconds. */
	public boolean foughtWithin(int seconds)
	{
		return fought && nanoTime.getAsLong() - lastCombatNanos < TimeUnit.SECONDS.toNanos(seconds);
	}

	/** Prayers that are on, in prayer book order. Never null; unmodifiable. */
	public List<Prayer> activePrayers()
	{
		return prayers;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGIN_SCREEN || event.getGameState() == GameState.HOPPING)
		{
			forget();
			// Both timers start over on login. Same offset as RuneLite's own regeneration meter
			hitpointRegen.restart(-2);
			specialRegen.restart();
			capeRegen.forget();
		}
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		int varbit = event.getVarbitId();
		if (varbit == VarbitID.PRAYER_RAPIDHEAL)
		{
			hitpointRegen.restart();
		}
		if (varbit == -1 || !PrayerDrain.concerns(varbit))
		{
			return;
		}
		readPrayers();
		// Swapping one prayer for another can pass through "all off" within one cycle; that is
		// not a flick, and it is not free
		int cycle = client.getGameCycle();
		if (prayers.isEmpty())
		{
			allOffCycle = cycle;
		}
		else if (allOffCycle != -1)
		{
			flicked |= allOffCycle != cycle;
			allOffCycle = -1;
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() == InventoryID.WORN)
		{
			readEquipment(event.getItemContainer());
		}
		else if (event.getContainerId() == InventoryID.INV)
		{
			inventoryChanged = true;
		}
	}

	/** Comes as soon as an attack is under way, well before its first hit. */
	@Subscribe
	public void onInteractingChanged(InteractingChanged event)
	{
		if (event.getSource() == client.getLocalPlayer() && isAttackable(event.getTarget()))
		{
			inCombat();
		}
	}

	/** Players are left out: following or trading one looks the same as attacking. */
	private static boolean isAttackable(Actor target)
	{
		if (!(target instanceof NPC))
		{
			return false;
		}
		NPCComposition npc = ((NPC) target).getTransformedComposition();
		return npc != null && npc.getActions() != null && Arrays.asList(npc.getActions()).contains("Attack");
	}

	private void inCombat()
	{
		fought = true;
		lastCombatNanos = nanoTime.getAsLong();
	}

	@Subscribe
	public void onHitsplatApplied(HitsplatApplied event)
	{
		int hitsplat = event.getHitsplat().getHitsplatType();
		boolean onPlayer = event.getActor() == client.getLocalPlayer();
		boolean harmless = HARMLESS_HITSPLATS.contains(hitsplat);
		// Poison goes on long after a fight
		if (!harmless && hitsplat != HitsplatID.POISON && hitsplat != HitsplatID.VENOM
			&& (onPlayer || event.getHitsplat().isMine()))
		{
			inCombat();
		}
		if (onPlayer && !harmless && event.getHitsplat().getAmount() > 0)
		{
			// Hitsplats come before the tick event, which counts one
			ticksSinceHurt = -1;
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		tickNanos = nanoTime.getAsLong();
		Player player = client.getLocalPlayer();
		if (player != null && isAttackable(player.getInteracting()))
		{
			// Slow weapons can leave longer between hits than the bars stay up
			inCombat();
		}
		tickPrayer();
		tickHitpoints();
		tickSpecial();
		inventoryChanged = false;
	}

	private void tickPrayer()
	{
		// Not every change of the variables comes with an event
		readPrayers();
		clock.tick(PrayerClock.Tick.builder()
			.points(client.getBoostedSkillLevel(Skill.PRAYER))
			.level(maxLevel(Skill.PRAYER))
			.effect(PrayerDrain.effect(PrayerDrain.active(client::getServerVarbitValue)))
			.resistance(Math.max(1, 60 + 2 * prayerBonus))
			.flicked(flicked)
			.regenLeft(client.getVarbitValue(VarbitID.PRAYER_REGENERATION_POTION_TIMER))
			.inventoryChanged(inventoryChanged)
			.build(), tickNanos);
		flicked = false;
		allOffCycle = prayers.isEmpty() ? client.getGameCycle() : -1;
	}

	private void tickHitpoints()
	{
		int current = client.getBoostedSkillLevel(Skill.HITPOINTS);
		int max = maxLevel(Skill.HITPOINTS);
		int period = hitpointPeriod();
		int change = lastHitpoints == -1 ? 0 : current - lastHitpoints;
		hitpointRegen.advance(period);
		capeRegen.advance(HITPOINT_REGEN_TICKS);

		int healed = regenBracelet ? 2 : 1;
		if (change == healed || change == 1 && current == max)
		{
			// The cape heals the same amount on its own timer; do not let it move this one
			if (!hitpointsCape || hitpointRegen.isKnown())
			{
				hitpointRegen.seen(period);
			}
		}
		if (change == -1 && lastHitpoints > max)
		{
			hitpointRegen.seen(period);
		}
		ticksSinceHurt = Math.min(HURT_TICKS, ticksSinceHurt + 1);
		lastHitpoints = current;
	}

	private void tickSpecial()
	{
		int special = client.getVarpValue(VarPlayerID.SA_ENERGY);
		if (special >= FULL_SPECIAL)
		{
			// Does not tick while full
			specialRegen.restart();
		}
		else
		{
			specialRegen.advance(specialPeriod());
			if (lastSpecial != -1 && special - lastSpecial == SPECIAL_REGEN)
			{
				specialRegen.restart();
			}
		}
		lastSpecial = special;
	}

	private int hitpointPeriod()
	{
		return prayers.contains(Prayer.RAPID_HEAL) ? HITPOINT_REGEN_TICKS / 2 : HITPOINT_REGEN_TICKS;
	}

	private int specialPeriod()
	{
		return lightbearer ? SPECIAL_REGEN_TICKS / 2 : SPECIAL_REGEN_TICKS;
	}

	private double partOfTick()
	{
		long millis = TimeUnit.NANOSECONDS.toMillis(nanoTime.getAsLong() - tickNanos);
		return Math.max(0, Math.min(1, millis / (double) PrayerClock.TICK_MILLIS));
	}

	private void readPrayers()
	{
		prayers = PrayerDrain.active(client::getVarbitValue);
		drainEffect = PrayerDrain.effect(prayers);
	}

	private void readEquipment(ItemContainer worn)
	{
		int bonus = 0;
		boolean ring = false;
		boolean cape = false;
		boolean bracelet = false;
		if (worn != null)
		{
			for (Item item : worn.getItems())
			{
				int id = item.getId();
				ItemStats stats = id == -1 ? null : itemManager.getItemStats(id);
				if (stats != null && stats.getEquipment() != null)
				{
					bonus += stats.getEquipment().getPrayer();
				}
				ring |= id == ItemID.LIGHTBEARER;
				cape |= HITPOINTS_CAPES.contains(id);
				bracelet |= id == ItemID.JEWL_BRACELET_REGEN;
			}
		}
		prayerBonus = bonus;
		regenBracelet = bracelet;
		if (ring != lightbearer)
		{
			lightbearer = ring;
			if (specialRegen.isKnown())
			{
				// Putting the ring on keeps the wait if under 25 ticks were left; taking it off starts over
				specialRegen.restart(Math.max(0, specialRegen.ticks() - SPECIAL_REGEN_TICKS / 2));
			}
		}
		if (cape != hitpointsCape)
		{
			hitpointsCape = cape;
			if (cape)
			{
				capeRegen.restart();
			}
			else
			{
				capeRegen.forget();
			}
		}
	}
}
