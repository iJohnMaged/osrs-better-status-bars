package com.barwright.vitals;

import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.MenuEntry;
import net.runelite.api.Skill;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetUtil;
import net.runelite.client.plugins.itemstats.Effect;
import net.runelite.client.plugins.itemstats.ItemStatChangesService;
import net.runelite.client.plugins.itemstats.RangeStatChange;
import net.runelite.client.plugins.itemstats.StatChange;
import net.runelite.client.plugins.itemstats.stats.Stat;
import net.runelite.client.plugins.itemstats.stats.Stats;

/** Works out what the item under the mouse would restore. Client thread only. */
@Singleton
public class HoverPreview
{
	private static final int NO_ITEM = -1;
	private static final int SURGE_RESTORE = 25;

	private final Client client;
	private final ItemStatChangesService itemStats;

	/** The item is looked up once per client cycle, its effect once per item and game tick. */
	private int cycle = -1;
	private int hovered = NO_ITEM;
	private int itemId = NO_ITEM;
	private int tick = -1;
	private final Map<BarType, Preview> previews = new EnumMap<>(BarType.class);

	@Inject
	HoverPreview(Client client, ItemStatChangesService itemStats)
	{
		this.client = client;
		this.itemStats = itemStats;
	}

	/** Null when nothing relevant is hovered. Cheap to call for every bar on every frame. */
	@Nullable
	public Preview get(BarType type)
	{
		int nowCycle = client.getGameCycle();
		if (nowCycle != cycle)
		{
			cycle = nowCycle;
			hovered = hoveredItem();
		}
		if (hovered == NO_ITEM)
		{
			return null;
		}

		int nowTick = client.getTickCount();
		if (hovered != itemId || nowTick != tick)
		{
			itemId = hovered;
			tick = nowTick;
			calculate();
		}
		return previews.get(type);
	}

	private int hoveredItem()
	{
		if (client.isMenuOpen() || client.isWidgetSelected())
		{
			return NO_ITEM;
		}
		MenuEntry[] entries = client.getMenu().getMenuEntries();
		Widget widget = entries.length == 0 ? null : entries[entries.length - 1].getWidget();
		if (widget == null)
		{
			return NO_ITEM;
		}
		int id = widget.getId();
		int group = WidgetUtil.componentToInterface(id);
		boolean holdsItems = id == InterfaceID.Inventory.ITEMS
			|| id == InterfaceID.Bankmain.ITEMS
			|| id == InterfaceID.SharedBank.ITEMS
			|| group == InterfaceID.EQUIPMENT_SIDE
			|| group == InterfaceID.BANKSIDE
			|| group == InterfaceID.SHARED_BANK_SIDE;
		return holdsItems ? widget.getItemId() : NO_ITEM;
	}

	private void calculate()
	{
		previews.clear();
		if (isSurgePotion(itemId))
		{
			// Cannot be drunk again until its cooldown ends
			if (client.getVarbitValue(VarbitID.SURGE_POTION_TIMER) == 0)
			{
				int special = client.getVarpValue(VarPlayerID.SA_ENERGY) / 10;
				int after = Math.min(100, special + SURGE_RESTORE);
				previews.put(BarType.SPECIAL_ATTACK,
					new Preview(after, after, special + SURGE_RESTORE - after, false));
			}
			return;
		}

		Effect effect = itemStats.getItemStatChanges(itemId);
		if (effect == null)
		{
			return;
		}
		StatChange[] changes = effect.calculate(client).getStatChanges();
		put(BarType.RUN_ENERGY, Stats.RUN_ENERGY, changes, client.getEnergy() / 100, 100);
		if (PrayerDrain.inLastManStanding(client::getVarbitValue)
			&& itemId != ItemID.BR_SHARK && itemId != ItemID.BR_TBWT_COOKED_KARAMBWAN)
		{
			calculateLastManStanding();
			return;
		}
		put(BarType.HITPOINTS, Stats.HITPOINTS, changes,
			client.getBoostedSkillLevel(Skill.HITPOINTS), VitalsTracker.maxLevel(client, Skill.HITPOINTS));
		put(BarType.PRAYER, Stats.PRAYER, changes,
			client.getBoostedSkillLevel(Skill.PRAYER), VitalsTracker.maxLevel(client, Skill.PRAYER));
	}

	/**
	 * RuneLite works out shares of a level from the account's own, but everyone is level 99 here.
	 * Only the minigame's supplies exist in it; nothing is shown for anything else.
	 */
	private void calculateLastManStanding()
	{
		int hitpoints = client.getBoostedSkillLevel(Skill.HITPOINTS);
		int prayer = client.getBoostedSkillLevel(Skill.PRAYER);
		switch (itemId)
		{
			case ItemID.BR_1DOSEPOTIONOFSARADOMIN:
			case ItemID.BR_2DOSEPOTIONOFSARADOMIN:
			case ItemID.BR_3DOSEPOTIONOFSARADOMIN:
			case ItemID.BR_4DOSEPOTIONOFSARADOMIN:
				// 15% + 2, and as much past the level
				put(BarType.HITPOINTS, hitpoints, 16, 99 + 16);
				break;
			case ItemID.BR_ANGLERFISH:
				put(BarType.HITPOINTS, hitpoints, 22, 99 + 22);
				break;
			case ItemID.BR_1DOSE2RESTORE:
			case ItemID.BR_2DOSE2RESTORE:
			case ItemID.BR_3DOSE2RESTORE:
			case ItemID.BR_4DOSE2RESTORE:
				// 25% + 8
				put(BarType.PRAYER, prayer, 32, 99);
				break;
			case ItemID.BR_SANFEW_SALVE_1_DOSE:
			case ItemID.BR_SANFEW_SALVE_2_DOSE:
			case ItemID.BR_SANFEW_SALVE_3_DOSE:
			case ItemID.BR_SANFEW_SALVE_4_DOSE:
				// 30% + 4
				put(BarType.PRAYER, prayer, 33, 99);
				break;
			default:
		}
	}

	private void put(BarType type, int current, int amount, int cap)
	{
		int after = Math.max(current, Math.min(cap, current + amount));
		previews.put(type, new Preview(after, after, amount - (after - current), false));
	}

	/**
	 * Hunter meats list hitpoints twice: once for the bite, once for the heal that follows a few
	 * seconds later. Both are worked out from the current level, so the second is added here.
	 */
	private void put(BarType type, Stat stat, StatChange[] changes, int current, int max)
	{
		int offered = 0;
		int after = current;
		int afterDelayed = current;
		boolean first = true;
		boolean upTo = false;
		for (StatChange change : changes)
		{
			if (change.getStat() != stat)
			{
				continue;
			}
			int amount = change.getTheoretical();
			offered += amount;
			// Food stops at the level or at what is already there, whichever is higher. Going past
			// that, as brews do, shows in the item's own result
			int capped = Math.max(0, Math.min(Math.max(max, afterDelayed), afterDelayed + amount));
			if (first)
			{
				after = amount > 0 ? Math.max(change.getAbsolute(), capped) : capped;
				afterDelayed = after;
				first = false;
			}
			else
			{
				afterDelayed = capped;
			}
			upTo |= change instanceof RangeStatChange
				&& ((RangeStatChange) change).getMinRelative() != change.getRelative();
		}
		if (offered != 0 || afterDelayed != current)
		{
			previews.put(type, new Preview(after, afterDelayed, Math.max(0, offered - (afterDelayed - current)), upTo));
		}
	}

	private static boolean isSurgePotion(int item)
	{
		return item == ItemID._1DOSESURGE || item == ItemID._2DOSESURGE
			|| item == ItemID._3DOSESURGE || item == ItemID._4DOSESURGE;
	}
}
