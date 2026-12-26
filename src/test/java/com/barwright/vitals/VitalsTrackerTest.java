package com.barwright.vitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import java.util.Arrays;
import java.util.Collections;
import net.runelite.api.Actor;
import net.runelite.api.GameState;
import net.runelite.api.Hitsplat;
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

	private void hit(Actor actor, int type, int amount)
	{
		Hitsplat hitsplat = mock(Hitsplat.class);
		when(hitsplat.getHitsplatType()).thenReturn(type);
		when(hitsplat.getAmount()).thenReturn(amount);
		when(hitsplat.isMine()).thenCallRealMethod();
		HitsplatApplied event = new HitsplatApplied();
		event.setActor(actor);
		event.setHitsplat(hitsplat);
		tracker.onHitsplatApplied(event);
	}

	@Test
	public void hitpointsInUseForTenSecondsAfterDamage()
	{
		Player me = mock(Player.class);
		when(game.client.getLocalPlayer()).thenReturn(me);
		hit(mock(Player.class), HitsplatID.DAMAGE_ME, 20);
		hit(me, HitsplatID.HEAL, 20);
		hit(me, HitsplatID.BLOCK_ME, 0);
		tick();
		assertFalse(tracker.get(BarType.HITPOINTS).isActive());

		// Counts even when food in the same tick hides it
		hit(me, HitsplatID.DAMAGE_ME, 20);
		tick();
		assertTrue(tracker.get(BarType.HITPOINTS).isActive());
		ticks(VitalsTracker.HURT_TICKS - 1);
		assertTrue(tracker.get(BarType.HITPOINTS).isActive());
		tick();
		assertFalse(tracker.get(BarType.HITPOINTS).isActive());
	}

	@Test
	public void combatLastsFromTheLastHitDealtOrTaken()
	{
		Player me = mock(Player.class);
		Player other = mock(Player.class);
		when(game.client.getLocalPlayer()).thenReturn(me);
		assertFalse("nothing yet", tracker.foughtWithin(300));
		hit(other, HitsplatID.DAMAGE_OTHER, 20);
		hit(other, HitsplatID.POISON, 6);
		hit(me, HitsplatID.POISON, 6);
		hit(me, HitsplatID.VENOM, 6);
		hit(me, HitsplatID.HEAL, 6);
		assertFalse("not a fight of ours", tracker.foughtWithin(300));

		hit(me, HitsplatID.BLOCK_ME, 0);
		now += 9_999_000_000L;
		assertTrue("a block counts", tracker.foughtWithin(10));
		now += 1_000_000L;
		assertFalse(tracker.foughtWithin(10));
		assertTrue(tracker.foughtWithin(11));

		hit(other, HitsplatID.BLOCK_ME, 0);
		assertTrue("our own miss counts", tracker.foughtWithin(1));
		login();
		assertFalse("forgotten on login", tracker.foughtWithin(300));
	}

	private static NPC npc(String... actions)
	{
		NPCComposition composition = mock(NPCComposition.class);
		when(composition.getActions()).thenReturn(actions);
		NPC npc = mock(NPC.class);
		when(npc.getTransformedComposition()).thenReturn(composition);
		return npc;
	}

	@Test
	public void combatStartsWithTheAttackAndLastsWhileTargeting()
	{
		Player me = mock(Player.class);
		NPC goblin = npc(null, "Attack", null);
		when(game.client.getLocalPlayer()).thenReturn(me);
		tracker.onInteractingChanged(new InteractingChanged(mock(Player.class), goblin));
		tracker.onInteractingChanged(new InteractingChanged(me, npc("Talk-to", null)));
		tracker.onInteractingChanged(new InteractingChanged(me, mock(NPC.class)));
		tracker.onInteractingChanged(new InteractingChanged(me, mock(Player.class)));
		tracker.onInteractingChanged(new InteractingChanged(me, null));
		assertFalse(tracker.foughtWithin(300));

		tracker.onInteractingChanged(new InteractingChanged(me, goblin));
		assertTrue("before any hit or tick", tracker.foughtWithin(1));

		when(me.getInteracting()).thenReturn(goblin);
		ticks(20);
		now += 500_000_000L;
		assertTrue("no blinking between hits", tracker.foughtWithin(1));
		when(me.getInteracting()).thenReturn(null);
		ticks(2);
		assertFalse(tracker.foughtWithin(1));
	}

	@Test
	public void prayersChangedWithoutAnEventAreNoticed()
	{
		game.varbits.put(Prayer.PIETY.getVarbit(), 1);
		tick();
		assertEquals(Collections.singletonList(Prayer.PIETY), tracker.activePrayers());
		assertTrue(tracker.prayerTime().isDraining());
		login();
		assertTrue(tracker.activePrayers().isEmpty());
		assertFalse(tracker.prayerTime().isDraining());
	}

	@Test
	public void timeStaysUpWhileFlicking()
	{
		pray(Prayer.PIETY, true);
		tick();
		PrayerTime before = tracker.prayerTime();
		game.serverVarbits.put(Prayer.PIETY.getVarbit(), 1);
		pray(Prayer.PIETY, false);
		assertEquals(before, tracker.prayerTime());
		assertTrue(tracker.prayerTimeAt(60).getMillis() > before.getMillis());

		// The click was late: the server still has it on after this tick
		tick();
		assertTrue(tracker.prayerTime().isDraining());
		game.serverVarbits.put(Prayer.PIETY.getVarbit(), 0);
		tick();
		assertFalse(tracker.prayerTime().isDraining());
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

	/** How far the estimate moves over two ticks, once a drained point has made it exact. */
	private int estimateAfter(Runnable withinTick)
	{
		pray(Prayer.PROTECT_FROM_MELEE, true);
		tick();
		game.level(Skill.PRAYER, 49, 70);
		tick();
		assertTrue(tracker.prayerTime().isExact());
		int before = tracker.prayerTime().getTicks();
		withinTick.run();
		ticks(2);
		return before - tracker.prayerTime().getTicks();
	}

	@Test
	public void aFlickFreesOneTick()
	{
		assertEquals(1, estimateAfter(() ->
		{
			pray(Prayer.PROTECT_FROM_MELEE, false);
			cycle += 5;
			pray(Prayer.PROTECT_FROM_MELEE, true);
		}));
	}

	@Test
	public void swappingIsNotAFlick()
	{
		assertEquals(2, estimateAfter(() ->
		{
			pray(Prayer.PROTECT_FROM_MELEE, false);
			pray(Prayer.PROTECT_FROM_MAGIC, true);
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
