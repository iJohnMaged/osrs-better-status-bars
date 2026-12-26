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
	private static final String SIZE_SUFFIX = "_preferredSize";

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
		Map<BarType, Point> places = arrange(look.arrangement, slots, look.spacing, gameArea());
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

	static Map<BarType, Point> arrange(Arrangement arrangement, Map<BarType, Slot> slots, int gap, Rectangle area)
	{
		Map<BarType, Point> places = new EnumMap<>(BarType.class);
		int centreX = area.x + area.width / 2;
		if (arrangement == Arrangement.STACKED)
		{
			int y = belowCharacter(area);
			for (Map.Entry<BarType, Slot> e : slots.entrySet())
			{
				places.put(e.getKey(), new Point(centreX - (int) e.getValue().bar.getCenterX(), y));
				y += e.getValue().size.height + gap;
			}
		}
		else if (arrangement == Arrangement.SIDE_BY_SIDE)
		{
			int total = -gap;
			int barTop = 0;
			for (Slot slot : slots.values())
			{
				total += slot.size.width + gap;
				barTop = Math.max(barTop, slot.bar.y);
			}
			int x = centreX - total / 2;
			for (Map.Entry<BarType, Slot> e : slots.entrySet())
			{
				places.put(e.getKey(), new Point(x, belowCharacter(area) + barTop - e.getValue().bar.y));
				x += e.getValue().size.width + gap;
			}
		}
		else
		{
			// Alternate left and right of the character, going outward
			int clearance = Math.min(80, area.width / 8);
			int left = centreX - clearance;
			int right = centreX + clearance;
			boolean onLeft = true;
			for (Map.Entry<BarType, Slot> e : slots.entrySet())
			{
				Dimension size = e.getValue().size;
				int y = area.y + area.height / 2 - (int) e.getValue().bar.getCenterY();
				if (onLeft)
				{
					left -= size.width;
					places.put(e.getKey(), new Point(left, y));
					left -= gap;
				}
				else
				{
					places.put(e.getKey(), new Point(right, y));
					right += size.width + gap;
				}
				onLeft = !onLeft;
			}
		}
		return places;
	}

	/** Under the character and above the chatbox. */
	private static int belowCharacter(Rectangle area)
	{
		return area.y + area.height * 6 / 10;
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
			if (event.getKey().equals(overlay.getName() + SIZE_SUFFIX))
			{
				adoptSize(overlay);
				return;
			}
		}
	}

	/** Also run at startup, for a size saved while the plugin was off. */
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
		overlay.setPreferredSize(null);
		overlayManager.saveOverlay(overlay);
	}

	/** Puts every bar back in the starting layout. */
	public void resetPositions()
	{
		for (BarOverlay bar : bars)
		{
			overlayManager.resetOverlay(bar);
		}
	}
}
