package com.barwright.ui;

import com.barwright.options.TextMode;
import com.barwright.options.TextPosition;
import com.barwright.options.TimePosition;
import com.barwright.theme.BarModel;
import com.barwright.theme.BarPainter;
import com.barwright.theme.BarStyle;
import com.barwright.vitals.BarType;
import com.barwright.vitals.HoverPreview;
import com.barwright.vitals.PrayerTime;
import com.barwright.vitals.Preview;
import com.barwright.vitals.Vital;
import com.barwright.vitals.VitalsTracker;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.SpriteID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** One status bar. */
public class BarOverlay extends Overlay
{
	private static final Color REGEN_COLOR = new Color(255, 255, 255, 170);
	private static final int WARNING_PERIOD = 900;
	private static final int INSET = 4;
	/** No text beside this one. */
	private static final int NOTHING = Integer.MIN_VALUE;

	private final BarType type;
	private final Client client;
	private final VitalsTracker tracker;
	private final HoverPreview hover;
	private final AppearanceStore store;
	private final SpriteCache sprites;
	private final DragKey dragKey;

	private final BarPainter painter = new BarPainter();
	private final Visibility visibility = new Visibility();
	private final Smoother smoother = new Smoother();

	/** Layout while the bar is being resized, and the size it was made for. */
	private BarLayout resizeLayout;
	private Dimension resizeKey;
	private Appearance.Bar resizeBar;

	/** The drag of an edge going on now, or null. Swing thread only, like RuneLite's own handling of it. */
	private EdgeDrag edgeDrag;

	public BarOverlay(BarType type, Client client, VitalsTracker tracker, HoverPreview hover,
		AppearanceStore store, SpriteCache sprites, DragKey dragKey)
	{
		this.type = type;
		this.client = client;
		this.tracker = tracker;
		this.hover = hover;
		this.store = store;
		this.sprites = sprites;
		this.dragKey = dragKey;

		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		setMovable(true);
		setSnappable(false);
		setResizable(true);
		setMinimumSize(8);
	}

	@Override
	public String getName()
	{
		return nameOf(type);
	}

	/** Also the key RuneLite saves a bar's position under, so it must not change. */
	static String nameOf(BarType type)
	{
		return "Barwright_" + type.name();
	}

	public BarType getType()
	{
		return type;
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		return render(g, System.currentTimeMillis());
	}

	Dimension render(Graphics2D g, long now)
	{
		Appearance look = store.get();
		Appearance.Bar bar = look.bar(type);
		if (!bar.settings.isShow())
		{
			return null;
		}

		Vital vital = tracker.get(type);
		PrayerTime time = type == BarType.PRAYER ? tracker.prayerTime() : PrayerTime.NOT_DRAINING;
		boolean low = Visibility.low(bar.settings.getLowThreshold(), vital)
			|| time.isDraining() && time.getMillis() <= look.timeWarningMillis && look.timeWarningMillis > 0;

		boolean visible = visibility.visible(
			Visibility.needed(bar.settings.getShowWhen(), vital, low), now, look.hideDelay);
		if (!dragKey.isHeld() && (!visible || look.hideWhileBanking && isBankOpen()))
		{
			return null;
		}

		BarLayout layout = layout(look, bar);
		BarStyle style = bar.styles.get(vital.getCondition());
		Preview preview = look.previewEnabled ? hover.get(type) : null;

		g.translate(layout.bar.x, layout.bar.y);
		painter.paint(g, style, model(look, vital, preview, low, now),
			bar.settings.getDirection(), layout.bar.width, layout.bar.height, look.opacity);
		g.translate(-layout.bar.x, -layout.bar.y);
		if (look.opacity < 1)
		{
			g.setComposite(AlphaComposite.SrcOver.derive(look.opacity));
		}

		drawIcon(g, layout);
		g.setFont(bar.font);
		drawText(g, look, bar, layout, style, vital, preview, time);
		return layout.size;
	}

	private BarModel model(Appearance look, Vital vital, Preview preview, boolean low, long now)
	{
		double shown = smoother.next(clamp(vital.getFraction()), now, look.smoothing);
		double after = shown;
		double delayed = shown;
		double wasted = 0;
		if (preview != null)
		{
			if (preview.getAfter() != vital.getCurrent())
			{
				after = clamp((double) preview.getAfter() / vital.getMax());
			}
			delayed = preview.getAfterDelayed() == preview.getAfter() ? after
				: Math.max(after, clamp((double) preview.getAfterDelayed() / vital.getMax()));
			if (look.wasteEnabled)
			{
				wasted = clamp((double) preview.getWasted() / vital.getMax());
			}
		}

		boolean regen = type == BarType.HITPOINTS && look.hpRegen || type == BarType.SPECIAL_ATTACK && look.specRegen;
		double warning = !low || !look.warningEnabled ? 0
			: look.warningPulse ? 0.25 + 0.75 * Appearance.wave(now, WARNING_PERIOD) : 1;

		return BarModel.builder()
			.value(shown)
			.preview(after)
			.previewDelayed(delayed)
			.wasted(wasted)
			.regen(regen ? vital.getRegen() : -1)
			.gainColor(look.gainColor(now))
			.lossColor(look.lossColor(now))
			.wasteColor(look.wasteColor)
			.regenColor(REGEN_COLOR)
			.warning(warning)
			.warningColor(look.warningColor)
			.nowMillis(now)
			.build();
	}

	private void drawIcon(Graphics2D g, BarLayout layout)
	{
		if (layout.icon == null)
		{
			return;
		}
		drawIcon(g, layout.icon);
	}

	private void drawIcon(Graphics2D g, Rectangle room)
	{
		BufferedImage icon = sprites.get(iconSprite(), Math.min(room.width, room.height));
		if (icon != null)
		{
			g.drawImage(icon, room.x + (room.width - icon.getWidth()) / 2, room.y + (room.height - icon.getHeight()) / 2, null);
		}
	}

	private int iconSprite()
	{
		switch (type)
		{
			case HITPOINTS:
				return SpriteID.OrbIcon.HITPOINTS;
			case PRAYER:
				return SpriteID.OrbIcon.PRAYER;
			case RUN_ENERGY:
				return SpriteID.OrbIcon.RUN;
			default:
				return SpriteID.OrbIcon.SPECIAL;
		}
	}

	private void drawText(Graphics2D g, Appearance look, Appearance.Bar bar, BarLayout layout, BarStyle style,
		Vital vital, Preview preview, PrayerTime time)
	{
		boolean horizontal = bar.settings.getDirection().isHorizontal();
		TextMode mode = bar.settings.getText();

		String number = BarText.number(mode, vital);
		if (preview != null && look.previewText)
		{
			String change = BarText.change(mode, vital, preview);
			number = number.isEmpty() || change.isEmpty() ? number + change : number + " " + change;
		}

		String timeText = "";
		if (type == BarType.PRAYER && look.timeShow)
		{
			PrayerTime after = preview != null && look.previewTime && preview.getAfter() != vital.getCurrent()
				? tracker.prayerTimeAt(preview.getAfter()) : null;
			timeText = BarText.time(look.timeFormat, look.timeApprox, time, after);
		}

		TextPosition numberAt = bar.settings.getTextPosition();
		TextPosition timeAt = look.timePosition == TimePosition.WITH_NUMBER ? numberAt
			: TextPosition.valueOf(look.timePosition.name());

		// The icon goes wherever the number goes
		int icon = layout.numberIcon;
		int numberEnd = NOTHING;
		if (layout.number != null)
		{
			int timeWidth = horizontal && layout.time != null && layout.timeBefore == layout.numberBefore && !timeText.isEmpty()
				? g.getFontMetrics().stringWidth(timeText) + BarLayout.GAP : 0;
			numberEnd = drawOutside(g, icon, number, layout.number, horizontal, layout.numberBefore, NOTHING, timeWidth, style);
			number = "";
			icon = 0;
		}
		else if (numberAt == TextPosition.BEFORE || numberAt == TextPosition.AFTER)
		{
			// Number is off, so only a preview amount could be left; it has no room outside
			numberAt = TextPosition.CENTRE;
		}
		if (layout.time != null)
		{
			// A previewed number can need more than its room: start past it
			boolean sameSide = horizontal && layout.number != null && layout.timeBefore == layout.numberBefore;
			drawOutside(g, 0, timeText, layout.time, horizontal, layout.timeBefore, sameSide ? numberEnd : NOTHING, 0, style);
			timeText = "";
		}

		if (numberAt == timeAt)
		{
			drawInside(g, icon, number, timeText, layout.bar, numberAt, horizontal, style);
			return;
		}
		drawInside(g, icon, number, "", layout.bar, numberAt, horizontal, style);
		drawInside(g, 0, "", timeText, layout.bar, timeAt, horizontal, style);
	}

	/**
	 * @param icon size of the icon in front of the text, or 0
	 * @param from where the text next to it on the same side ended, or NOTHING
	 * @param more width still to come beyond this text, to be kept on screen as well
	 * @return where this text ended, seen from the bar
	 */
	private int drawOutside(Graphics2D g, int icon, String text, Rectangle room, boolean horizontal, boolean before,
		int from, int more, BarStyle style)
	{
		if (text.isEmpty())
		{
			return NOTHING;
		}
		if (!horizontal)
		{
			draw(g, icon, text, room, TextDrawer.Align.CENTRE, style);
			return NOTHING;
		}
		int width = width(g, icon, text);
		int x;
		if (before)
		{
			int right = from == NOTHING ? room.x + room.width : Math.min(room.x + room.width, from - BarLayout.GAP);
			x = Math.max(right - width, screenLeft() + more);
		}
		else
		{
			int left = from == NOTHING ? room.x : Math.max(room.x, from + BarLayout.GAP);
			x = Math.min(left, screenRight() - width - more);
		}
		drawAt(g, icon, text, x, room, style);
		return before ? x : x + width;
	}

	/** Moves text that would run off the screen back onto it. */
	private void draw(Graphics2D g, int icon, String text, Rectangle room, TextDrawer.Align align, BarStyle style)
	{
		int width = width(g, icon, text);
		int x = align == TextDrawer.Align.LEFT ? room.x
			: align == TextDrawer.Align.RIGHT ? room.x + room.width - width
			: room.x + (room.width - width) / 2;
		x = Math.max(Math.min(x, screenRight() - width), screenLeft());
		drawAt(g, icon, text, x, room, style);
	}

	private static int width(Graphics2D g, int icon, String text)
	{
		return lead(icon, text) + g.getFontMetrics().stringWidth(text);
	}

	/** Width in front of the text. */
	private static int lead(int icon, String text)
	{
		return icon == 0 || text.isEmpty() ? icon : icon + BarLayout.NUMBER_ICON_GAP;
	}

	private void drawAt(Graphics2D g, int icon, String text, int x, Rectangle room, BarStyle style)
	{
		if (icon > 0)
		{
			drawIcon(g, new Rectangle(x, room.y + (room.height - icon) / 2, icon, icon));
		}
		TextDrawer.draw(g, text, new Rectangle(x + lead(icon, text), room.y, 0, room.height), TextDrawer.Align.LEFT, style);
	}

	/** Screen edges as seen from this overlay, a pixel in for the text outline. */
	private int screenLeft()
	{
		return 1 - getBounds().x;
	}

	private int screenRight()
	{
		return client.getCanvasWidth() - 1 - getBounds().x;
	}

	/** Start is left or top. An upright bar is narrow, so it stacks icon, number and time. */
	private void drawInside(Graphics2D g, int icon, String number, String time, Rectangle bar, TextPosition position,
		boolean horizontal, BarStyle style)
	{
		if (icon == 0 && number.isEmpty() && time.isEmpty())
		{
			return;
		}
		if (horizontal)
		{
			String text = number.isEmpty() || time.isEmpty() ? number + time : number + "  " + time;
			Rectangle room = new Rectangle(bar.x + INSET, bar.y, bar.width - 2 * INSET, bar.height);
			draw(g, icon, text, room, position == TextPosition.START ? TextDrawer.Align.LEFT
				: position == TextPosition.END ? TextDrawer.Align.RIGHT : TextDrawer.Align.CENTRE, style);
			return;
		}
		int line = g.getFontMetrics().getHeight();
		int height = icon + (number.isEmpty() ? 0 : line) + (time.isEmpty() ? 0 : line);
		int y = position == TextPosition.START ? bar.y + INSET
			: position == TextPosition.END ? bar.y + bar.height - INSET - height
			: bar.y + (bar.height - height) / 2;
		if (icon > 0)
		{
			drawIcon(g, new Rectangle(bar.x + (bar.width - icon) / 2, y, icon, icon));
			y += icon;
		}
		if (!number.isEmpty())
		{
			draw(g, 0, number, new Rectangle(bar.x, y, bar.width, line), TextDrawer.Align.CENTRE, style);
			y += line;
		}
		if (!time.isEmpty())
		{
			draw(g, 0, time, new Rectangle(bar.x, y, bar.width, line), TextDrawer.Align.CENTRE, style);
		}
	}

	private boolean isBankOpen()
	{
		Widget bank = client.getWidget(InterfaceID.Bankmain.UNIVERSE);
		return bank != null && !bank.isHidden();
	}

	/** RuneLite only sets a preferred size while an edge is dragged; afterwards it is saved as settings. */
	private BarLayout layout(Appearance look, Appearance.Bar bar)
	{
		Dimension dragged = getPreferredSize();
		if (dragged == null)
		{
			resizeLayout = null;
			return bar.layout;
		}
		if (resizeLayout == null || resizeBar != bar || !dragged.equals(resizeKey))
		{
			resizeLayout = resized(look, bar, dragged);
			resizeKey = new Dimension(dragged);
			resizeBar = bar;
		}
		return resizeLayout;
	}

	private BarLayout resized(Appearance look, Appearance.Bar bar, Dimension target)
	{
		Dimension size = bar.layout.resized(target, bar.settings);
		return new BarLayout(bar.settings, type == BarType.PRAYER && look.timeShow ? look.timePosition : null,
			look.timeFormat, TextDrawer.metrics(bar.font), size.width, size.height);
	}

	/** RuneLite calls this for every step of an edge drag, and moves the preferred location right after. */
	@Override
	public void setPreferredSize(Dimension size)
	{
		if (size == null)
		{
			edgeDrag = null;
		}
		else if (dragKey.isHeld())
		{
			Appearance look = store.get();
			Appearance.Bar bar = look.bar(type);
			if (edgeDrag == null)
			{
				boolean pinned = getPreferredLocation() == null;
				if (pinned)
				{
					// A bar in the starting layout has to stay where it is, or it would be centred again
					setPreferredLocation(getBounds().getLocation());
				}
				edgeDrag = new EdgeDrag(getPreferredLocation(), bar.layout.size, pinned);
			}
			edgeDrag.step(getPreferredLocation(), size, resized(look, bar, size).size);
		}
		super.setPreferredSize(size);
	}

	/**
	 * Settles the location at the end of an edge drag.
	 *
	 * @return the size the bar ended up with if it left the starting layout by this, else null
	 */
	Dimension finishEdgeDrag()
	{
		EdgeDrag drag = edgeDrag;
		Dimension target = getPreferredSize();
		if (drag == null || target == null || getPreferredLocation() == null)
		{
			return null;
		}
		Appearance look = store.get();
		Dimension size = resized(look, look.bar(type), target).size;
		drag.finish(getPreferredLocation(), size);
		return drag.pinned ? size : null;
	}

	private static double clamp(double v)
	{
		return Math.max(0, Math.min(1, v));
	}
}
