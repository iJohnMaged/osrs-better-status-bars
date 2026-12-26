package com.barwright.vitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.google.inject.Guice;
import net.runelite.api.Menu;
import net.runelite.api.MenuEntry;
import net.runelite.api.Skill;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.plugins.itemstats.ItemStatChanges;
import org.junit.Before;
import org.junit.Test;

/** Uses RuneLite's real item data. */
public class HoverPreviewTest
{
	private static final ItemStatChanges ITEMS = Guice.createInjector().getInstance(ItemStatChanges.class);

	private final GameMock game = new GameMock();
	private final Menu menu = mock(Menu.class);
	private final Widget widget = mock(Widget.class);
	private final HoverPreview preview = new HoverPreview(game.client, ITEMS::get);
	private int cycle;

	@Before
	public void setUp()
	{
		MenuEntry entry = mock(MenuEntry.class);
		when(entry.getWidget()).thenReturn(widget);
		when(menu.getMenuEntries()).thenReturn(new MenuEntry[]{mock(MenuEntry.class), entry});
		when(game.client.getMenu()).thenReturn(menu);
		when(widget.getId()).thenReturn(InterfaceID.Inventory.ITEMS);
		game.level(Skill.HITPOINTS, 50, 99);
		game.level(Skill.PRAYER, 30, 70);
		when(game.client.getEnergy()).thenReturn(5000);
	}

	private Preview hover(int item, BarType type)
	{
		when(widget.getItemId()).thenReturn(item);
		when(game.client.getGameCycle()).thenReturn(++cycle);
		when(game.client.getTickCount()).thenReturn(cycle);
		return preview.get(type);
	}

	@Test
	public void food()
	{
		assertEquals(new Preview(70, 70, 0, false), hover(ItemID.SHARK, BarType.HITPOINTS));
		assertNull(hover(ItemID.SHARK, BarType.PRAYER));
		assertNull(hover(ItemID.SHARK, BarType.SPECIAL_ATTACK));
	}

	@Test
	public void foodPastTheCapIsWaste()
	{
		game.level(Skill.HITPOINTS, 90, 99);
		assertEquals(new Preview(99, 99, 11, false), hover(ItemID.SHARK, BarType.HITPOINTS));
		game.level(Skill.HITPOINTS, 99, 99);
		assertEquals(new Preview(99, 99, 20, false), hover(ItemID.SHARK, BarType.HITPOINTS));
		// Already boosted: eating changes nothing
		game.level(Skill.HITPOINTS, 110, 99);
		assertEquals(new Preview(110, 110, 20, false), hover(ItemID.SHARK, BarType.HITPOINTS));
	}

	@Test
	public void overhealingFoodGoesPastTheLevel()
	{
		game.level(Skill.HITPOINTS, 99, 99);
		assertEquals(new Preview(121, 121, 0, false), hover(ItemID.ANGLERFISH, BarType.HITPOINTS));
	}

	@Test
	public void hunterMeatHealsTwice()
	{
		assertEquals(new Preview(64, 76, 0, false), hover(ItemID.ANTELOPEMOON_COOKED, BarType.HITPOINTS));
		game.level(Skill.HITPOINTS, 80, 99);
		assertEquals(new Preview(94, 99, 7, false), hover(ItemID.ANTELOPEMOON_COOKED, BarType.HITPOINTS));
	}

	@Test
	public void potions()
	{
		assertEquals(new Preview(54, 54, 0, false), hover(ItemID._4DOSEPRAYERRESTORE, BarType.PRAYER));
		assertNull(hover(ItemID._4DOSEPRAYERRESTORE, BarType.HITPOINTS));
		assertEquals(new Preview(65, 65, 0, false), hover(ItemID._4DOSE1ENERGY, BarType.RUN_ENERGY));
	}

	@Test
	public void poorlyCookedKarambwanHurts()
	{
		assertEquals(new Preview(45, 45, 0, false), hover(ItemID.TBWT_POORLY_COOKED_KARAMBWAN, BarType.HITPOINTS));
		game.level(Skill.HITPOINTS, 3, 99);
		assertEquals(0, hover(ItemID.TBWT_POORLY_COOKED_KARAMBWAN, BarType.HITPOINTS).getAfter());
	}

	@Test
	public void rangesShowTheBestCase()
	{
		Preview eel = hover(ItemID.CAVE_EEL, BarType.HITPOINTS);
		assertEquals(62, eel.getAfter());
		assertTrue(eel.isUpTo());
	}

	@Test
	public void surgePotionUnlessCoolingDown()
	{
		game.varps.put(VarPlayerID.SA_ENERGY, 900);
		assertEquals(new Preview(100, 100, 15, false), hover(ItemID._2DOSESURGE, BarType.SPECIAL_ATTACK));
		game.varbits.put(VarbitID.SURGE_POTION_TIMER, 20);
		assertNull(hover(ItemID._2DOSESURGE, BarType.SPECIAL_ATTACK));
	}

	@Test
	public void lastManStandingCapsAtNinetyNine()
	{
		game.level(Skill.HITPOINTS, 60, 40);
		game.varbits.put(VarbitID.BR_INGAME, 1);
		assertEquals(new Preview(80, 80, 0, false), hover(ItemID.BR_SHARK, BarType.HITPOINTS));
	}

	@Test
	public void lastManStandingAlwaysMatchesALevel99Account()
	{
		int[] supplies = {ItemID.BR_4DOSEPOTIONOFSARADOMIN, ItemID.BR_4DOSE2RESTORE, ItemID.BR_SANFEW_SALVE_4_DOSE,
			ItemID.BR_SHARK, ItemID.BR_TBWT_COOKED_KARAMBWAN};
		for (int item : supplies)
		{
			for (int current : new int[]{20, 90, 99, 110})
			{
				for (BarType type : new BarType[]{BarType.HITPOINTS, BarType.PRAYER})
				{
					game.varbits.remove(VarbitID.BR_INGAME);
					game.level(Skill.HITPOINTS, current, 99);
					game.level(Skill.PRAYER, current, 99);
					Preview outside = hover(item, type);
					game.varbits.put(VarbitID.BR_INGAME, 1);
					game.level(Skill.HITPOINTS, current, 40);
					game.level(Skill.PRAYER, current, 1);
					assertEquals(outside, hover(item, type));
				}
			}
		}
	}

	@Test
	public void nothingWhenNotHoveringAnItem()
	{
		assertNull(hover(ItemID.LIGHTBEARER, BarType.HITPOINTS));
		assertNull(hover(-1, BarType.HITPOINTS));

		when(game.client.isMenuOpen()).thenReturn(true);
		assertNull(hover(ItemID.SHARK, BarType.HITPOINTS));
		when(game.client.isMenuOpen()).thenReturn(false);
		when(game.client.isWidgetSelected()).thenReturn(true);
		assertNull(hover(ItemID.SHARK, BarType.HITPOINTS));
		when(game.client.isWidgetSelected()).thenReturn(false);
		when(widget.getId()).thenReturn(InterfaceID.Wornitems.UNIVERSE);
		assertNull(hover(ItemID.SHARK, BarType.HITPOINTS));
		when(menu.getMenuEntries()).thenReturn(new MenuEntry[0]);
		assertNull(hover(ItemID.SHARK, BarType.HITPOINTS));
	}

	@Test
	public void looksAtTheMenuOncePerCycle()
	{
		hover(ItemID.SHARK, BarType.HITPOINTS);
		clearInvocations(game.client);
		when(game.client.getGameCycle()).thenReturn(++cycle);
		for (BarType type : BarType.values())
		{
			preview.get(type);
			preview.get(type);
		}
		verify(game.client, times(1)).getMenu();
	}
}
