package com.barwright.ui;

import com.barwright.vitals.VitalsTracker;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.Prayer;
import net.runelite.api.SkullIcon;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** The player's own active prayers above their character. */
public class OverheadPrayerOverlay extends Overlay
{
	private static final Color PLATE = new Color(20, 18, 15, 150);
	private static final Color TIME_OUTLINE = new Color(0, 0, 0, 200);
	private static final int PLATE_PADDING = 3;

	/** Height above the model where the game starts drawing its own overhead things. */
	private static final int HEAD_GAP = 15;
	/** Pixels the game's health bar, prayer or skull icon and chat text take, stacked upward. */
	private static final int HEALTH_BAR = 10;
	private static final int HEAD_ICON = 27;
	private static final int CHAT_TEXT = 16;

	private final Client client;
	private final VitalsTracker tracker;
	private final AppearanceStore store;
	private final SpriteCache sprites;

	/** Reused every frame. */
	private final List<BufferedImage> icons = new ArrayList<>();

	@Inject
	OverheadPrayerOverlay(Client client, VitalsTracker tracker, AppearanceStore store, SpriteCache sprites)
	{
		this.client = client;
		this.tracker = tracker;
		this.store = store;
		this.sprites = sprites;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.UNDER_WIDGETS);
	}

	@Override
	public String getName()
	{
		return "Barwright_OVERHEAD_PRAYERS";
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		Appearance look = store.get();
		Player player = client.getLocalPlayer();
		if (!look.overheadShow || player == null)
		{
			return null;
		}
		List<Prayer> active = tracker.activePrayers();
		if (active.isEmpty())
		{
			return null;
		}
		Point head = headLocation(player);
		if (head != null)
		{
			draw(g, look, active, head.getX() + look.overheadOffsetX,
				head.getY() - nativeHeight(player) - look.overheadOffsetY);
		}
		return null;
	}

	/** Draws upward from the bottom centre. */
	void draw(Graphics2D g, Appearance look, List<Prayer> active, int centreX, int bottom)
	{
		icons.clear();
		for (Prayer prayer : active)
		{
			int sprite = PrayerSprites.of(prayer);
			if (sprite == -1 || look.overheadHideNative && PrayerSprites.isOverhead(prayer))
			{
				continue;
			}
			BufferedImage icon = sprites.get(sprite, look.overheadSize);
			if (icon != null)
			{
				icons.add(icon);
			}
		}

		String time = look.overheadTime ? BarText.time(look.timeFormat, look.timeApprox, tracker.prayerTime(), null) : "";
		if (icons.isEmpty() && time.isEmpty())
		{
			return;
		}

		g.setFont(FontManager.getRunescapeSmallFont());
		FontMetrics metrics = g.getFontMetrics();
		int timeHeight = time.isEmpty() ? 0 : metrics.getHeight();
		int cell = look.overheadSize + look.overheadSpacing;
		int columns = Math.min(look.overheadPerRow, icons.size());
		int rows = icons.isEmpty() ? 0 : (icons.size() + look.overheadPerRow - 1) / look.overheadPerRow;
		int gridWidth = Math.max(0, columns * cell - look.overheadSpacing);
		int gridHeight = Math.max(0, rows * cell - look.overheadSpacing);
		int top = bottom - timeHeight - gridHeight;

		if (look.overheadOpacity < 1)
		{
			g.setComposite(AlphaComposite.SrcOver.derive(look.overheadOpacity));
		}
		if (look.overheadBackground)
		{
			int width = Math.max(gridWidth, time.isEmpty() ? 0 : metrics.stringWidth(time)) + 2 * PLATE_PADDING;
			g.setColor(PLATE);
			g.fillRoundRect(centreX - width / 2, top - PLATE_PADDING, width, gridHeight + timeHeight + 2 * PLATE_PADDING, 6, 6);
		}

		for (int i = 0; i < icons.size(); i++)
		{
			int row = i / look.overheadPerRow;
			int inRow = Math.min(look.overheadPerRow, icons.size() - row * look.overheadPerRow);
			int rowWidth = inRow * cell - look.overheadSpacing;
			BufferedImage icon = icons.get(i);
			int x = centreX - rowWidth / 2 + i % look.overheadPerRow * cell + (look.overheadSize - icon.getWidth()) / 2;
			int y = top + row * cell + (look.overheadSize - icon.getHeight()) / 2;
			g.drawImage(icon, x, y, null);
		}
		if (!time.isEmpty())
		{
			TextDrawer.draw(g, time, centreX - metrics.stringWidth(time) / 2, bottom - metrics.getDescent(), Color.WHITE, TIME_OUTLINE);
		}
	}

	private Point headLocation(Player player)
	{
		LocalPoint at = player.getLocalLocation();
		WorldView view = player.getWorldView();
		if (at == null || view == null)
		{
			return null;
		}
		int height = player.getLogicalHeight() + player.getAnimationHeightOffset() + HEAD_GAP;
		int z = Perspective.getFootprintTileHeight(client, at, view.getPlane(), player.getFootprintSize()) - height;
		return Perspective.localToCanvas(client, view.getId(), at.getX(), at.getY(), z);
	}

	/** The health bar's room is always kept, so the icons stay still as it comes and goes. */
	private static int nativeHeight(Player player)
	{
		int height = HEALTH_BAR;
		if (player.getOverheadIcon() != null)
		{
			height += HEAD_ICON;
		}
		if (player.getSkullIcon() != SkullIcon.NONE)
		{
			height += HEAD_ICON;
		}
		String text = player.getOverheadText();
		if (text != null && !text.isEmpty() && player.getOverheadCycle() > 0)
		{
			height += CHAT_TEXT;
		}
		return height;
	}
}
