package com.barwright.vitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import java.util.Arrays;
import java.util.Collections;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Prayer;
import net.runelite.api.Skill;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.game.ItemEquipmentStats;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;
import org.junit.Before;
import org.junit.Test;

public class VitalsTrackerTest
{
	private static final int HOLY_SYMBOL = 1718;

	private final GameMock game = new GameMock();
	private final ItemManager items = mock(ItemManager.class);
	private long now = 1_000_000_000L;
	private int cycle;
	private final VitalsTracker tracker = new VitalsTracker(game.client, items, () -> now);

	@Before
	public void setUp()
	{
		game.level(Skill.HITPOINTS, 80, 99);
		game.level(Skill.PRAYER, 50, 70);
		when(game.client.getGameCycle()).thenAnswer(i -> cycle);
		when(items.getItemStats(HOLY_SYMBOL)).thenReturn(
			new ItemStats(true, 0, 0, ItemEquipmentStats.builder().prayer(15).build()));
		tracker.reset();
	}

	private void tick()
	{
		now += 600_000_000L;
		cycle += 30;
		tracker.onGameTick(new GameTick());
	}

	private void ticks(int count)
	{
		for (int i = 0; i < count; i++)
		{
			tick();
		}
	}

	private void pray(Prayer prayer, boolean on)
	{
		game.varbits.put(prayer.getVarbit(), on ? 1 : 0);
		VarbitChanged event = new VarbitChanged();
		event.setVarbitId(prayer.getVarbit());
		tracker.onVarbitChanged(event);
	}

	private ItemContainer worn(int... ids)
	{
		ItemContainer worn = mock(ItemContainer.class);
		when(worn.getItems()).thenReturn(Arrays.stream(ids).mapToObj(id -> new Item(id, 1)).toArray(Item[]::new));
		return worn;
	}

	private void wear(int... ids)
	{
		tracker.onItemContainerChanged(new ItemContainerChanged(InventoryID.WORN, worn(ids)));
	}

	private void login()
	{
		GameStateChanged event = new GameStateChanged();
		event.setGameState(GameState.LOGIN_SCREEN);
		tracker.onGameStateChanged(event);
	}

	@Test
	public void readsLevels()
	{
		Vital hitpoints = tracker.get(BarType.HITPOINTS);
		assertEquals(80, hitpoints.getCurrent());
		assertEquals(99, hitpoints.getMax());
		assertEquals(80 / 99d, hitpoints.getFraction(), 1e-9);
		assertEquals(70, tracker.get(BarType.PRAYER).getMax());

		game.varbits.put(VarbitID.BR_INGAME, 1);
		assertEquals(99, tracker.get(BarType.PRAYER).getMax());
	}

	@Test
	public void safeBeforeLogin()
	{
		game.level(Skill.HITPOINTS, 0, 0);
		game.level(Skill.PRAYER, 0, 0);
		tracker.reset();
		for (BarType type : BarType.values())
		{
			assertTrue(tracker.get(type).getMax() >= 1);
			assertEquals(0, tracker.get(type).getFraction(), 0);
		}
		assertFalse(tracker.prayerTime().isDraining());
		assertTrue(tracker.activePrayers().isEmpty());
	}

	@Test
	public void runAndSpecial()
	{
		when(game.client.getEnergy()).thenReturn(4567);
		game.varps.put(VarPlayerID.OPTION_RUN, 1);
		game.varps.put(VarPlayerID.SA_ENERGY, 250);
		game.varps.put(VarPlayerID.SA_ATTACK, 1);
		assertEquals(new Vital(45, 100, 0.4567, true, Condition.NONE, -1), tracker.get(BarType.RUN_ENERGY));
		game.varbits.put(VarbitID.STAMINA_ACTIVE, 1);
		assertEquals(Condition.STAMINA, tracker.get(BarType.RUN_ENERGY).getCondition());
		assertEquals(25, tracker.get(BarType.SPECIAL_ATTACK).getCurrent());
		assertTrue(tracker.get(BarType.SPECIAL_ATTACK).isActive());
	}

	@Test
	public void poisonVenomDisease()
	{
		game.varps.put(VarPlayerID.DISEASE, 5);
		assertEquals(Condition.DISEASE, tracker.get(BarType.HITPOINTS).getCondition());
		game.varps.put(VarPlayerID.POISON, 20);
		assertEquals(Condition.POISON, tracker.get(BarType.HITPOINTS).getCondition());
		game.varps.put(VarPlayerID.POISON, 1_000_006);
		assertEquals(Condition.VENOM, tracker.get(BarType.HITPOINTS).getCondition());
		// Negative means immune
		game.varps.put(VarPlayerID.POISON, -20);
		game.varps.put(VarPlayerID.DISEASE, 0);
		assertEquals(Condition.NONE, tracker.get(BarType.HITPOINTS).getCondition());
	}

	@Test
	public void hitpointsInUseForTenSecondsAfterDamage()
	{
		tick();
		assertFalse(tracker.get(BarType.HITPOINTS).isActive());
		game.level(Skill.HITPOINTS, 70, 99);
		tick();
		assertTrue(tracker.get(BarType.HITPOINTS).isActive());
		ticks(VitalsTracker.HURT_TICKS - 1);
		assertTrue(tracker.get(BarType.HITPOINTS).isActive());
		tick();
		assertFalse(tracker.get(BarType.HITPOINTS).isActive());
	}

	@Test
	public void fadingBoostIsNotDamage()
	{
		game.level(Skill.HITPOINTS, 110, 99);
		tick();
		game.level(Skill.HITPOINTS, 109, 99);
		tick();
		assertFalse(tracker.get(BarType.HITPOINTS).isActive());
	}

	@Test
	public void prayerTimeUsesPrayersAndGear()
	{
		assertFalse(tracker.prayerTime().isDraining());
		pray(Prayer.PROTECT_FROM_MELEE, true);
		assertTrue(tracker.get(BarType.PRAYER).isActive());
		assertEquals(Collections.singletonList(Prayer.PROTECT_FROM_MELEE), tracker.activePrayers());
		tick();
		// 50 points of 60 at 12 a tick, from the middle of an unknown first point
		assertEquals(50 * 5, tracker.prayerTime().getTicks(), 3);
		wear(HOLY_SYMBOL);
		tick();
		assertEquals(50 * 7.5, tracker.prayerTime().getTicks(), 5);
		assertEquals(tracker.prayerTime().getTicks() + 75, tracker.prayerTimeAt(60).getTicks());
	}

	@Test
	public void gearWornBeforeThePluginStartsCounts()
	{
		ItemContainer already = worn(HOLY_SYMBOL);
		when(game.client.getItemContainer(InventoryID.WORN)).thenReturn(already);
		game.varbits.put(Prayer.PIETY.getVarbit(), 1);
		tracker.reset();
		tick();
		assertEquals(50 * 90 / 24d, tracker.prayerTime().getTicks(), 3);
	}

	/** How far the estimate moves over one tick, once a drained point has made it exact. */
	private int estimateAfter(Runnable withinTick)
	{
		pray(Prayer.PIETY, true);
		tick();
		// 24 a tick against 60: a point is gone after the second or third
		ticks(2);
		game.level(Skill.PRAYER, 49, 70);
		tick();
		assertTrue(tracker.prayerTime().isExact());
		int before = tracker.prayerTime().getTicks();
		withinTick.run();
		tick();
		return before - tracker.prayerTime().getTicks();
	}

	@Test
	public void flickingIsFree()
	{
		assertEquals(0, estimateAfter(() ->
		{
			pray(Prayer.PIETY, false);
			cycle += 5;
			pray(Prayer.PIETY, true);
		}));
	}

	@Test
	public void swappingIsNotAFlick()
	{
		assertEquals(1, estimateAfter(() ->
		{
			pray(Prayer.PIETY, false);
			pray(Prayer.RIGOUR, true);
		}));
	}

	@Test
	public void specialRegeneration()
	{
		game.varps.put(VarPlayerID.SA_ENERGY, 1000);
		tick();
		assertEquals(-1, tracker.get(BarType.SPECIAL_ATTACK).getRegen(), 0);
		game.varps.put(VarPlayerID.SA_ENERGY, 500);
		ticks(25);
		assertEquals(0.5, tracker.get(BarType.SPECIAL_ATTACK).getRegen(), 1e-9);
		now += 300_000_000L;
		assertEquals(0.51, tracker.get(BarType.SPECIAL_ATTACK).getRegen(), 1e-9);

		// 25 ticks left: the ring starts a full 25 tick wait
		wear(ItemID.LIGHTBEARER);
		assertEquals(0.02, tracker.get(BarType.SPECIAL_ATTACK).getRegen(), 1e-9);
	}

	@Test
	public void specialRegenerationIsUnknownUntilSeen()
	{
		game.varps.put(VarPlayerID.SA_ENERGY, 500);
		ticks(5);
		assertEquals(-1, tracker.get(BarType.SPECIAL_ATTACK).getRegen(), 0);
		game.varps.put(VarPlayerID.SA_ENERGY, 600);
		tick();
		assertEquals(0, tracker.get(BarType.SPECIAL_ATTACK).getRegen(), 0);
	}

	@Test
	public void hitpointsRegeneration()
	{
		login();
		ticks(52);
		assertEquals(0.5, tracker.get(BarType.HITPOINTS).getRegen(), 1e-9);
		pray(Prayer.RAPID_HEAL, true);
		assertEquals(0, tracker.get(BarType.HITPOINTS).getRegen(), 1e-9);
		ticks(25);
		assertEquals(0.5, tracker.get(BarType.HITPOINTS).getRegen(), 1e-9);
		game.level(Skill.HITPOINTS, 99, 99);
		assertEquals(-1, tracker.get(BarType.HITPOINTS).getRegen(), 0);
	}

	@Test
	public void hitpointsCapeHasItsOwnTimer()
	{
		login();
		ticks(12);
		wear(ItemID.SKILLCAPE_HITPOINTS);
		ticks(5);
		assertEquals(0.15, tracker.get(BarType.HITPOINTS).getRegen(), 1e-9);
		// The natural timer is through and starts over; the cape's is now ahead
		ticks(87);
		assertEquals(0.92, tracker.get(BarType.HITPOINTS).getRegen(), 1e-9);
	}
}
