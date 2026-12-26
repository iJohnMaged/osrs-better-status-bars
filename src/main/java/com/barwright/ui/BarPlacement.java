package com.barwright.ui;

import com.barwright.BarwrightConfig;
import com.barwright.options.Arrangement;
import com.barwright.vitals.BarType;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.RequiredArgsConstructor;
import net.runelite.api.Client;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.ui.overlay.OverlayManager;

/** Places bars that were never dragged, and turns a dragged edge into size settings. */
@Singleton
public class BarPlacement
{
	/** Names RuneLite saves an overlay's place under, after the overlay's own name. */
	private static final String SIZE = "_preferredSize";
	private static final String LOCATION = "_preferredLocation";
	private static final String ORIGIN_X = "_originX";
	private static final String ORIGIN_Y = "_originY";
	private static final String[] ALL_SAVED = {SIZE, LOCATION, ORIGIN_X, ORIGIN_Y, "_origin", "_preferredPosition"};

	/** The chatbox and its tabs. In resizable mode they lie over the game. */
	private static final int CHATBOX_HEIGHT = 165;

	private final Client client;
	private final AppearanceStore store;
	private final OverlayManager overlayManager;
	private final ConfigManager configManager;

	private volatile List<BarOverlay> bars = new ArrayList<>();

	@Inject
	BarPlacement(Client client, AppearanceStore store, OverlayManager overlayManager, ConfigManager configManager)
	{
		this.client = client;
		this.store = store;
		this.overlayManager = overlayManager;
		this.configManager = configManager;
	}

	public void setBars(List<BarOverlay> bars)
	{
		this.bars = bars;
	}

	/** Before each frame. RuneLite draws a bar without a saved position wherever its bounds are. */
	public void placeBars()
	{
		boolean needed = false;
		for (BarOverlay bar : bars)
		{
			needed |= bar.getPreferredLocation() == null;
		}
		if (!needed)
		{
			return;
		}

		Appearance look = store.get();
		// Bars that were dragged away keep their place, so the others do not jump
		Map<BarType, Slot> slots = new EnumMap<>(BarType.class);
		for (BarType type : BarType.values())
		{
			Appearance.Bar bar = look.bar(type);
			if (bar.settings.isShow())
			{
				slots.put(type, new Slot(bar.layout.size, bar.layout.bar));
			}
		}
		Rectangle area = gameArea();
		Map<BarType, Point> places = arrange(look.arrangement, slots, look.spacing, area, chatTop(area));
		for (BarOverlay bar : bars)
		{
			Point place = places.get(bar.getType());
			if (place != null && bar.getPreferredLocation() == null)
			{
				bar.getBounds().setLocation(place);
			}
		}
	}

	/** A bar's overlay, and the bar itself within it: icons and outside text do not count for lining up. */
	@RequiredArgsConstructor
	static class Slot
	{
		final Dimension size;
		final Rectangle bar;
	}

	/**
	 * @param area where the game is drawn, with the character in the middle
	 * @param bottom the lowest a bar may reach
	 */
	static Map<BarType, Point> arrange(Arrangement arrangement, Map<BarType, Slot> slots, int gap, Rectangle area, int bottom)
	{
		Map<BarType, Point> places = new EnumMap<>(BarType.class);
		int centreX = area.x + area.width / 2;
		if (arrangement == Arrangement.AROUND_CHARACTER)
		{
			// Alternate left and right of the character
			Map<BarType, Slot> left = new EnumMap<>(BarType.class);
			Map<BarType, Slot> right = new EnumMap<>(BarType.class);
			for (Map.Entry<BarType, Slot> e : slots.entrySet())
			{
				(left.size() == right.size() ? left : right).put(e.getKey(), e.getValue());
			}
			placeBeside(places, left, true, gap, area, bottom);
			placeBeside(places, right, false, gap, area, bottom);
			return places;
		}

		List<Map<BarType, Slot>> rows = new ArrayList<>();
		int rowWidth = 0;
		for (Map.Entry<BarType, Slot> e : slots.entrySet())
		{
			int width = e.getValue().size.width;
			if (rows.isEmpty() || arrangement == Arrangement.STACKED || rowWidth + gap + width > area.width)
			{
				rows.add(new EnumMap<>(BarType.class));
				rowWidth = -gap;
			}
			rows.get(rows.size() - 1).put(e.getKey(), e.getValue());
			rowWidth += gap + width;
		}

		int height = -gap;
		for (Map<BarType, Slot> row : rows)
		{
			height += rowHeight(row) + gap;
		}
		// Under the character, or higher if that would run over the chatbox
		int y = fit(area.y + area.height * 6 / 10, height, area.y, bottom);
		for (Map<BarType, Slot> row : rows)
		{
			int x = arrangement == Arrangement.STACKED
				? centreX - (int) row.values().iterator().next().bar.getCenterX()
				: centreX - width(row, gap) / 2;
			placeRow(places, row, x, y, gap);
			y += rowHeight(row) + gap;
		}
		return places;
	}

	/** One side of the character: going outward if there is room for that, else on top of each other. */
	private static void placeBeside(Map<BarType, Point> places, Map<BarType, Slot> side, boolean left, int gap, Rectangle area, int bottom)
	{
		int widest = 0;
		int stackHeight = -gap;
		for (Slot slot : side.values())
		{
			widest = Math.max(widest, slot.size.width);
			stackHeight += slot.size.height + gap;
		}
		int centreX = area.x + area.width / 2;
		int centreY = area.y + area.height / 2;
		int room = area.width / 2;
		int clearance = Math.min(80, area.width / 8);

		if (clearance + width(side, gap) <= room)
		{
			int y = fit(centreY - rowHeight(side) / 2, rowHeight(side), area.y, bottom);
			// Left of the character the first bar is the nearest one too
			int x = centreX + (left ? -clearance : clearance);
			int barTop = barTop(side);
			for (Map.Entry<BarType, Slot> e : side.entrySet())
			{
				Slot slot = e.getValue();
				x -= left ? slot.size.width : 0;
				places.put(e.getKey(), new Point(x, y + barTop - slot.bar.y));
				x += left ? -gap : slot.size.width + gap;
			}
			return;
		}

		clearance = Math.max(0, Math.min(clearance, room - widest));
		int y = fit(centreY - stackHeight / 2, stackHeight, area.y, bottom);
		for (Map.Entry<BarType, Slot> e : side.entrySet())
		{
			Dimension size = e.getValue().size;
			places.put(e.getKey(), new Point(left ? centreX - clearance - size.width : centreX + clearance, y));
			y += size.height + gap;
		}
	}

	private static void placeRow(Map<BarType, Point> places, Map<BarType, Slot> row, int x, int y, int gap)
	{
		int barTop = barTop(row);
		for (Map.Entry<BarType, Slot> e : row.entrySet())
		{
			places.put(e.getKey(), new Point(x, y + barTop - e.getValue().bar.y));
			x += e.getValue().size.width + gap;
		}
	}

	private static int width(Map<BarType, Slot> row, int gap)
	{
		int width = -gap;
		for (Slot slot : row.values())
		{
			width += slot.size.width + gap;
		}
		return width;
	}

	/** Bars in a row line up by their own top, whatever is above them. */
	private static int barTop(Map<BarType, Slot> row)
	{
		int top = 0;
		for (Slot slot : row.values())
		{
			top = Math.max(top, slot.bar.y);
		}
		return top;
	}

	private static int rowHeight(Map<BarType, Slot> row)
	{
		int barTop = barTop(row);
		int height = 0;
		for (Slot slot : row.values())
		{
			height = Math.max(height, barTop - slot.bar.y + slot.size.height);
		}
		return height;
	}

	private static int fit(int y, int height, int top, int bottom)
	{
		return Math.max(top, Math.min(y, bottom - height));
	}

	private int chatTop(Rectangle area)
	{
		return area.y + area.height - (client.isResized() ? CHATBOX_HEIGHT : 0);
	}

	/** Where the world is drawn: part of the window in fixed mode, all of it otherwise. */
	private Rectangle gameArea()
	{
		if (client.getViewportWidth() > 0 && client.getViewportHeight() > 0)
		{
			return new Rectangle(client.getViewportXOffset(), client.getViewportYOffset(),
				client.getViewportWidth(), client.getViewportHeight());
		}
		return new Rectangle(client.getRealDimensions());
	}

	/**
	 * RuneLite has just saved a new size for one of the bars: keep it as length and thickness,
	 * the only place sizes live, and drop RuneLite's copy.
	 */
	public void onRuneLiteConfigChanged(ConfigChanged event)
	{
		if (!RuneLiteConfig.GROUP_NAME.equals(event.getGroup()) || event.getNewValue() == null)
		{
			return;
		}
		for (BarOverlay overlay : bars)
		{
			if (event.getKey().equals(overlay.getName() + SIZE))
			{
				adoptSize(overlay);
				return;
			}
		}
	}

	/**
	 * The key for moving overlays was let go, perhaps before the mouse button. RuneLite then
	 * forgets about the drag without saving it.
	 */
	public void finishDrags()
	{
		for (BarOverlay overlay : bars)
		{
			adoptSize(overlay);
		}
	}

	/** Does nothing for a bar that was not resized. */
	public void adoptSize(BarOverlay overlay)
	{
		Dimension dragged = overlay.getPreferredSize();
		if (dragged == null)
		{
			return;
		}
		Appearance.Bar bar = store.get().bar(overlay.getType());
		Dimension size = bar.layout.resized(dragged, bar.settings);
		String prefix = overlay.getType().getKeyPrefix();
		store.batch(() ->
		{
			configManager.setConfiguration(BarwrightConfig.GROUP, prefix + "Length", size.width);
			configManager.setConfiguration(BarwrightConfig.GROUP, prefix + "Thickness", size.height);
		});
		Dimension pinned = overlay.finishEdgeDrag();
		overlay.setPreferredSize(null);
		overlayManager.saveOverlay(overlay);
		if (pinned != null)
		{
			anchor(overlay, pinned);
		}
	}

	/**
	 * Makes a bar that just left the starting layout keep to the nearest part of the window, as
	 * RuneLite does for a bar that is moved. Only RuneLite can set that directly, so it is written
	 * the way RuneLite saves it and read back by adding the bar again.
	 */
	private void anchor(BarOverlay overlay, Dimension size)
	{
		Dimension window = client.getRealDimensions();
		Point at = overlay.getPreferredLocation();
		int x = third(at.x + size.width / 2, window.width);
		int y = third(at.y + size.height / 2, window.height);
		Point relative = new Point(at.x - window.width * x / 2, at.y - window.height * y / 2);

		String name = overlay.getName();
		configManager.setConfiguration(RuneLiteConfig.GROUP_NAME, name + LOCATION, relative);
		configManager.setConfiguration(RuneLiteConfig.GROUP_NAME, name + ORIGIN_X, new String[]{"LEFT", "CENTER", "RIGHT"}[x]);
		configManager.setConfiguration(RuneLiteConfig.GROUP_NAME, name + ORIGIN_Y, new String[]{"TOP", "CENTER", "BOTTOM"}[y]);
		overlayManager.remove(overlay);
		overlayManager.add(overlay);
	}

	/** 0 for the start, 1 for the middle tenth, 2 for the end. */
	private static int third(int centre, int length)
	{
		return centre > length * 0.55 ? 2 : centre >= length * 0.45 ? 1 : 0;
	}

	/** Puts every bar back in the starting layout, also while the plugin is off. */
	public void resetPositions()
	{
		if (bars.isEmpty())
		{
			for (BarType type : BarType.values())
			{
				for (String saved : ALL_SAVED)
				{
					configManager.unsetConfiguration(RuneLiteConfig.GROUP_NAME, BarOverlay.nameOf(type) + saved);
				}
			}
		}
		for (BarOverlay bar : bars)
		{
			overlayManager.resetOverlay(bar);
		}
	}
}
