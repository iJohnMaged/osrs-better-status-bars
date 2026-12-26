package com.barwright.ui;

import com.barwright.BarSettings;
import com.barwright.BarwrightConfig;
import com.barwright.theme.BarStyle;
import com.barwright.theme.CornerShape;
import com.barwright.theme.FillStyle;
import com.barwright.theme.FrameStyle;
import com.barwright.vitals.Condition;
import java.awt.Color;
import java.util.EnumMap;
import java.util.Map;

/** Turns a theme plus the user's overrides into the final look of a bar. */
final class StyleResolver
{
	private static final Color POISON = new Color(70, 160, 50);
	private static final Color VENOM = new Color(20, 110, 80);
	private static final Color DISEASE = new Color(175, 150, 45);
	private static final Color STAMINA = new Color(235, 115, 30);

	private StyleResolver()
	{
	}

	/** One style per condition; conditions that are switched off get the normal style. */
	static Map<Condition, BarStyle> resolve(BarStyle themeStyle, BarwrightConfig config, BarSettings settings)
	{
		BarStyle base = override(themeStyle, config, settings);

		Map<Condition, BarStyle> styles = new EnumMap<>(Condition.class);
		for (Condition condition : Condition.values())
		{
			boolean wanted = condition == Condition.STAMINA ? config.runStamina() : config.hpConditions();
			Color color = wanted ? conditionColor(condition) : null;
			styles.put(condition, color == null ? base : recolor(base, color));
		}
		return styles;
	}

	static BarStyle override(BarStyle style, BarwrightConfig config, BarSettings settings)
	{
		BarStyle.BarStyleBuilder builder = style.toBuilder();
		if (config.fill() != FillStyle.THEME)
		{
			builder.fill(config.fill());
		}
		if (config.frame() != FrameStyle.THEME)
		{
			builder.frame(config.frame());
		}
		if (config.shape() != CornerShape.THEME)
		{
			builder.shape(config.shape());
		}
		if (config.customFont())
		{
			builder.font(config.font().getFont());
		}
		if (config.customTextColor())
		{
			builder.textColor(config.textColor());
		}
		builder.background(withAlpha(style.getBackground(),
			Math.round(style.getBackground().getAlpha() * config.backgroundOpacity() / 100f)));
		builder.animated(style.isAnimated() && config.animations());
		BarStyle result = builder.build();
		return settings.isCustomColor() ? recolor(result, settings.getColor()) : result;
	}

	/** Changes the main colour and moves the accent by the same distance it had from the old one. */
	static BarStyle recolor(BarStyle style, Color color)
	{
		float[] from = hsb(style.getColor());
		float[] accent = hsb(style.getAccent());
		float[] to = hsb(color);
		// A grey has no hue of its own to keep a distance from
		float hueShift = from[1] == 0 || accent[1] == 0 ? 0 : accent[0] - from[0];
		Color moved = Color.getHSBColor(
			to[0] + hueShift,
			clamp(to[1] + accent[1] - from[1]),
			clamp(to[2] + accent[2] - from[2]));
		int alpha = Math.round(style.getAccent().getAlpha() * color.getAlpha() / 255f);
		return style.toBuilder().color(color).accent(withAlpha(moved, alpha)).build();
	}

	static Color withAlpha(Color color, int alpha)
	{
		return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(255, alpha)));
	}

	private static Color conditionColor(Condition condition)
	{
		switch (condition)
		{
			case POISON:
				return POISON;
			case VENOM:
				return VENOM;
			case DISEASE:
				return DISEASE;
			case STAMINA:
				return STAMINA;
			default:
				return null;
		}
	}

	private static float[] hsb(Color c)
	{
		return Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
	}

	private static float clamp(float v)
	{
		return Math.max(0f, Math.min(1f, v));
	}
}
