package com.barwright;

import com.barwright.options.BarDirection;
import com.barwright.options.IconPosition;
import com.barwright.options.ShowWhen;
import com.barwright.options.TextMode;
import com.barwright.options.TextPosition;
import com.barwright.theme.Theme;
import com.barwright.vitals.BarType;
import java.awt.Color;
import lombok.Value;

/** One bar's own settings, read once per settings change. */
@Value
public class BarSettings
{
	boolean show;
	Theme theme;
	BarDirection direction;
	int length;
	int thickness;
	ShowWhen showWhen;
	TextMode text;
	TextPosition textPosition;
	IconPosition icon;
	int lowThreshold;
	boolean customColor;
	Color color;

	public static BarSettings of(BarwrightConfig config, BarType type)
	{
		switch (type)
		{
			case HITPOINTS:
				return new BarSettings(
					config.hpShow(),
					config.hpTheme(),
					config.hpDirection(),
					config.hpLength(),
					config.hpThickness(),
					config.hpShowWhen(),
					config.hpText(),
					config.hpTextPosition(),
					config.hpIcon(),
					config.hpLowThreshold(),
					config.hpCustomColor(),
					config.hpColor());
			case PRAYER:
				return new BarSettings(
					config.prayerShow(),
					config.prayerTheme(),
					config.prayerDirection(),
					config.prayerLength(),
					config.prayerThickness(),
					config.prayerShowWhen(),
					config.prayerText(),
					config.prayerTextPosition(),
					config.prayerIcon(),
					config.prayerLowThreshold(),
					config.prayerCustomColor(),
					config.prayerColor());
			case RUN_ENERGY:
				return new BarSettings(
					config.runShow(),
					config.runTheme(),
					config.runDirection(),
					config.runLength(),
					config.runThickness(),
					config.runShowWhen(),
					config.runText(),
					config.runTextPosition(),
					config.runIcon(),
					config.runLowThreshold(),
					config.runCustomColor(),
					config.runColor());
			default:
				return new BarSettings(
					config.specShow(),
					config.specTheme(),
					config.specDirection(),
					config.specLength(),
					config.specThickness(),
					config.specShowWhen(),
					config.specText(),
					config.specTextPosition(),
					config.specIcon(),
					config.specLowThreshold(),
					config.specCustomColor(),
					config.specColor());
		}
	}
}
