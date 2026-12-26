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

	/** Also the key RuneLite saves this bar's position under, so it must not change. */
	@Override
	public String getName()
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
		Rectangle room = layout.icon;
		BufferedImage icon = sprites.get(iconSprite(), room.width);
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

		if (layout.number != null)
		{
			drawOutside(g, number, layout.number, horizontal, layout.numberBefore, style);
			number = "";
		}
		else if (numberAt == TextPosition.BEFORE || numberAt == TextPosition.AFTER)
		{
			// Number is off, so only a preview amount could be left; it has no room outside
			numberAt = TextPosition.CENTRE;
		}
		if (layout.time != null)
		{
			drawOutside(g, timeText, layout.time, horizontal, layout.timeBefore, style);
			timeText = "";
		}

		if (!number.isEmpty() && !timeText.isEmpty() && numberAt == timeAt)
		{
			if (horizontal)
			{
				drawInside(g, number + "  " + timeText, layout.bar, numberAt, true, 0, 1, style);
			}
			else
			{
				drawInside(g, number, layout.bar, numberAt, false, 0, 2, style);
				drawInside(g, timeText, layout.bar, numberAt, false, 1, 2, style);
			}
			return;
		}
		drawInside(g, number, layout.bar, numberAt, horizontal, 0, 1, style);
		drawInside(g, timeText, layout.bar, timeAt, horizontal, 0, 1, style);
	}

	private static void drawOutside(Graphics2D g, String text, Rectangle room, boolean horizontal, boolean before, BarStyle style)
	{
		if (!text.isEmpty())
		{
			TextDrawer.Align align = !horizontal ? TextDrawer.Align.CENTRE
				: before ? TextDrawer.Align.RIGHT : TextDrawer.Align.LEFT;
			TextDrawer.draw(g, text, room, align, style);
		}
	}

	/** Start is left or top. A vertical bar stacks its lines. */
	private static void drawInside(Graphics2D g, String text, Rectangle bar, TextPosition position, boolean horizontal,
		int line, int lines, BarStyle style)
	{
		if (text.isEmpty())
		{
			return;
		}
		if (horizontal)
		{
			Rectangle room = new Rectangle(bar.x + INSET, bar.y, bar.width - 2 * INSET, bar.height);
			TextDrawer.draw(g, text, room, position == TextPosition.START ? TextDrawer.Align.LEFT
				: position == TextPosition.END ? TextDrawer.Align.RIGHT : TextDrawer.Align.CENTRE, style);
			return;
		}
		int height = g.getFontMetrics().getHeight();
		int top = position == TextPosition.START ? bar.y + INSET
			: position == TextPosition.END ? bar.y + bar.height - INSET - lines * height
			: bar.y + (bar.height - lines * height) / 2;
		TextDrawer.draw(g, text, new Rectangle(bar.x, top + line * height, bar.width, height), TextDrawer.Align.CENTRE, style);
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
			Dimension resized = bar.layout.resized(dragged, bar.settings);
			resizeLayout = new BarLayout(bar.settings, type == BarType.PRAYER && look.timeShow ? look.timePosition : null,
				look.timeFormat, TextDrawer.metrics(bar.font), resized.width, resized.height);
			resizeKey = new Dimension(dragged);
			resizeBar = bar;
		}
		return resizeLayout;
	}

	private static double clamp(double v)
	{
		return Math.max(0, Math.min(1, v));
	}
}
