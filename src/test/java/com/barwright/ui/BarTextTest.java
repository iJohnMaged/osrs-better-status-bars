package com.barwright.ui;

import static com.barwright.ui.Fixtures.time;
import static com.barwright.ui.Fixtures.vital;
import static org.junit.Assert.assertEquals;
import com.barwright.options.TextMode;
import com.barwright.options.TimeFormat;
import com.barwright.vitals.PrayerTime;
import org.junit.Test;

public class BarTextTest
{
	@Test
	public void numbers()
	{
		assertEquals("", BarText.number(TextMode.NONE, vital(45, 99)));
		assertEquals("45", BarText.number(TextMode.CURRENT, vital(45, 99)));
		assertEquals("121 / 99", BarText.number(TextMode.CURRENT_AND_MAX, vital(121, 99)));
		assertEquals("50%", BarText.number(TextMode.PERCENT, vital(35, 70)));
		assertEquals("54", BarText.number(TextMode.MISSING, vital(45, 99)));
		assertEquals("boosted is not missing", "0", BarText.number(TextMode.MISSING, vital(121, 99)));
	}

	@Test
	public void times()
	{
		assertEquals("1:23", BarText.time(TimeFormat.CLOCK, true, time(83_400, true), null));
		assertEquals("1:01:05", BarText.time(TimeFormat.CLOCK, true, time(3_665_000, true), null));
		assertEquals("83s", BarText.time(TimeFormat.SECONDS, true, time(83_400, true), null));
		assertEquals("83.4s", BarText.time(TimeFormat.PRECISE, true, time(83_400, true), null));
		assertEquals("139 ticks", BarText.time(TimeFormat.TICKS, true, time(83_400, true), null));
	}

	@Test
	public void estimatesAreMarkedOnlyWhenWanted()
	{
		assertEquals("~1:23", BarText.time(TimeFormat.CLOCK, true, time(83_400, false), null));
		assertEquals("1:23", BarText.time(TimeFormat.CLOCK, false, time(83_400, false), null));
	}

	@Test
	public void potionPreviewAndNotDraining()
	{
		assertEquals("1:23 > 5:10", BarText.time(TimeFormat.CLOCK, true, time(83_400, true), time(310_000, true)));
		assertEquals("", BarText.time(TimeFormat.CLOCK, true, PrayerTime.NOT_DRAINING, null));
	}
}
