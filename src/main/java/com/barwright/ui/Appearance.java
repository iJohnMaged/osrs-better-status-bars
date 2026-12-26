package com.barwright.ui;

import com.barwright.BarSettings;
import com.barwright.BarwrightConfig;
import com.barwright.options.Arrangement;
import com.barwright.options.TimeFormat;
import com.barwright.options.TimePosition;
import com.barwright.theme.BarStyle;
import com.barwright.theme.Theme;
import com.barwright.vitals.BarType;
import com.barwright.vitals.Condition;
import java.awt.Color;
import java.awt.Font;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiFunction;
import net.runelite.client.ui.FontManager;

/** All settings the overlays need, read once per change so that drawing never reads settings. */
class Appearance
{
	/** Alpha levels of a pulsing colour. */
	static final int PULSE_STEPS = 16;

	/** One bar, ready to draw. */
	static class Bar
	{
		final BarSettings settings;
		final Map<Condition, BarStyle> styles;
		final Font font;
		final BarLayout layout;

		Bar(BarSettings settings, Map<Condition, BarStyle> styles, Font font, BarLayout layout)
		{
			this.settings = settings;
			this.styles = styles;
			this.font = font;
			this.layout = layout;
		}
	}

	private final Map<BarType, Bar> bars = new EnumMap<>(BarType.class);

	final float opacity;
	final boolean smoothing;
	final boolean animations;
	final Arrangement arrangement;
	final int spacing;
	final boolean combatOnly;
	final int combatTimeout;
	final boolean hideWhileBanking;
	final int hideDelay;

	final boolean warningEnabled;
	final boolean warningPulse;
	final Color warningColor;

	final boolean previewEnabled;
	final boolean previewText;
	final boolean previewTime;
	private final Color[] gainColors;
	private final Color[] lossColors;

	final boolean hpRegen;
	final boolean specRegen;

	final boolean timeShow;
	final TimePosition timePosition;
	final TimeFormat timeFormat;
	final boolean timeApprox;
	final int timeWarningMillis;

	final boolean overheadShow;
	final boolean overheadHideNative;
	final int overheadSize;
	final int overheadPerRow;
	final int overheadSpacing;
	final int overheadOffsetX;
	final int overheadOffsetY;
	final float overheadOpacity;
	final boolean overheadBackground;
	final boolean overheadTime;

	Appearance(BarwrightConfig config)
	{
		this(config, Theme::style);
	}

	/** @param themes gives a theme's look for a bar */
	Appearance(BarwrightConfig config, BiFunction<Theme, BarType, BarStyle> themes)
	{
		opacity = config.opacity() / 100f;
		smoothing = config.smoothing();
		animations = config.animations();
		arrangement = config.arrangement();
		spacing = config.spacing();
		combatOnly = config.combatOnly();
		combatTimeout = config.combatTimeout();
		hideWhileBanking = config.hideWhileBanking();
		hideDelay = config.hideDelay();

		warningEnabled = config.warningEnabled();
		warningPulse = config.warningPulse() && animations;
		warningColor = config.warningColor();

		previewEnabled = config.previewEnabled();
		previewText = config.previewText();
		previewTime = config.previewTime();
		boolean pulse = config.previewPulse() && animations;
		gainColors = pulseColors(config.gainColor(), pulse);
		lossColors = pulseColors(config.lossColor(), pulse);

		hpRegen = config.hpRegen();
		specRegen = config.specRegen();

		timeShow = config.timeShow();
		timePosition = config.timePosition();
		timeFormat = config.timeFormat();
		timeApprox = config.timeApprox();
		timeWarningMillis = config.timeWarning() * 1000;

		overheadShow = config.overheadShow();
		overheadHideNative = config.overheadHideNative();
		overheadSize = config.overheadSize();
		overheadPerRow = config.overheadPerRow();
		overheadSpacing = config.overheadSpacing();
		overheadOffsetX = config.overheadOffsetX();
		overheadOffsetY = config.overheadOffsetY();
		overheadOpacity = config.overheadOpacity() / 100f;
		overheadBackground = config.overheadBackground();
		overheadTime = config.overheadTime();

		for (BarType type : BarType.values())
		{
			BarSettings settings = BarSettings.of(config, type);
			Theme theme = settings.getTheme() == Theme.SAME_AS_MAIN ? config.theme() : settings.getTheme();
			Map<Condition, BarStyle> styles = StyleResolver.resolve(themes.apply(theme, type), config, settings);
			Font font = styles.get(Condition.NONE).getFont();
			if (font == null)
			{
				font = FontManager.getRunescapeSmallFont();
			}
			TimePosition time = type == BarType.PRAYER && timeShow ? timePosition : null;
			BarLayout layout = new BarLayout(settings, time, timeFormat, TextDrawer.metrics(font),
				settings.getLength(), settings.getThickness());
			bars.put(type, new Bar(settings, styles, font, layout));
		}
	}

	Bar bar(BarType type)
	{
		return bars.get(type);
	}

	Color gainColor(long nowMillis)
	{
		return gainColors[pulseStep(nowMillis, gainColors.length)];
	}

	Color lossColor(long nowMillis)
	{
		return lossColors[pulseStep(nowMillis, lossColors.length)];
	}

	/** Strongest first, down to under half. A single colour when not pulsing. */
	private static Color[] pulseColors(Color color, boolean pulse)
	{
		if (!pulse)
		{
			return new Color[]{color};
		}
		Color[] colors = new Color[PULSE_STEPS];
		for (int i = 0; i < PULSE_STEPS; i++)
		{
			double strength = 1 - 0.55 * i / (PULSE_STEPS - 1);
			colors[i] = StyleResolver.withAlpha(color, (int) Math.round(color.getAlpha() * strength));
		}
		return colors;
	}

	private static int pulseStep(long nowMillis, int steps)
	{
		return steps == 1 ? 0 : (int) Math.round((1 - wave(nowMillis, 1200)) * (steps - 1));
	}

	/** 0 to 1 and back once per period. */
	static double wave(long nowMillis, int periodMillis)
	{
		return 0.5 + 0.5 * Math.sin(2 * Math.PI * Math.floorMod(nowMillis, periodMillis) / periodMillis);
	}
}
