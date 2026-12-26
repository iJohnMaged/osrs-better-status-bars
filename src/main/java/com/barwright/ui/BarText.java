package com.barwright.ui;

import com.barwright.options.TextMode;
import com.barwright.options.TimeFormat;
import com.barwright.vitals.PrayerTime;
import com.barwright.vitals.Preview;
import com.barwright.vitals.Vital;
import java.util.Locale;
import javax.annotation.Nullable;

/** Words the numbers on a bar. */
final class BarText
{
	private BarText()
	{
	}

	/** Never null; empty for NONE. */
	static String number(TextMode mode, Vital vital)
	{
		switch (mode)
		{
			case CURRENT:
				return Integer.toString(vital.getCurrent());
			case CURRENT_AND_MAX:
				return vital.getCurrent() + " / " + vital.getMax();
			case PERCENT:
				return percent(vital.getCurrent(), vital.getMax()) + "%";
			case MISSING:
				return Integer.toString(shown(mode, vital.getCurrent(), vital.getMax()));
			default:
				return "";
		}
	}

	/** Such as "+20", "+14 +12" for a delayed second heal or "+30 max"; empty for no change. */
	static String change(TextMode mode, Vital vital, Preview preview)
	{
		String now = signed(mode, vital.getCurrent(), preview.getAfter(), vital.getMax());
		String later = signed(mode, preview.getAfter(), preview.getAfterDelayed(), vital.getMax());
		String text = now.isEmpty() || later.isEmpty() ? now + later : now + " " + later;
		return preview.isUpTo() && !text.isEmpty() ? text + " max" : text;
	}

	private static String signed(TextMode mode, int from, int to, int max)
	{
		int change = shown(mode, to, max) - shown(mode, from, max);
		if (change == 0)
		{
			return "";
		}
		return (change > 0 ? "+" : "") + change + (mode == TextMode.PERCENT ? "%" : "");
	}

	/** The number a mode shows for a reading, so that a change always adds up with it. */
	private static int shown(TextMode mode, int value, int max)
	{
		switch (mode)
		{
			case PERCENT:
				return percent(value, max);
			case MISSING:
				return Math.max(0, max - value);
			default:
				return value;
		}
	}

	private static int percent(int value, int max)
	{
		return (int) Math.round(100.0 * value / max);
	}

	/** Time left, with what it would become when a potion is hovered; empty when not draining. */
	static String time(TimeFormat format, boolean markEstimates, PrayerTime time, @Nullable PrayerTime after)
	{
		if (!time.isDraining())
		{
			return "";
		}
		String text = (markEstimates && !time.isExact() ? "~" : "") + time(format, time);
		return after == null || !after.isDraining() ? text : text + " > " + time(format, after);
	}

	private static String time(TimeFormat format, PrayerTime time)
	{
		long millis = Math.max(0, time.getMillis());
		long seconds = millis / 1000;
		switch (format)
		{
			case SECONDS:
				return seconds + "s";
			case PRECISE:
				return seconds + "." + millis % 1000 / 100 + "s";
			case TICKS:
				return time.getTicks() + " ticks";
			default:
				return seconds >= 3600
					? String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
					: String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
		}
	}

	static String widestNumber(TextMode mode)
	{
		switch (mode)
		{
			case CURRENT_AND_MAX:
				return "000 / 000";
			case PERCENT:
				return "000%";
			case NONE:
				return "";
			default:
				return "000";
		}
	}

	static String widestTime(TimeFormat format)
	{
		switch (format)
		{
			case SECONDS:
				return "~0000s";
			case PRECISE:
				return "~0000.0s";
			case TICKS:
				return "~0000 ticks";
			default:
				return "~00:00";
		}
	}
}
