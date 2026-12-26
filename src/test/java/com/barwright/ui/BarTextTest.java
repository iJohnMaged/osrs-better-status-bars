package com.barwright.ui;

import static com.barwright.ui.Fixtures.time;
import static com.barwright.ui.Fixtures.vital;
import static org.junit.Assert.assertEquals;
import com.barwright.options.TextMode;
import com.barwright.options.TimeFormat;
import com.barwright.vitals.PrayerTime;
import com.barwright.vitals.Preview;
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
	public void previewChanges()
	{
		assertEquals("+20", BarText.change(TextMode.CURRENT, vital(45, 99), new Preview(65, 65, 0, false)));
		assertEquals("+14 +12", BarText.change(TextMode.CURRENT, vital(45, 99), new Preview(59, 71, 0, false)));
		assertEquals("-5", BarText.change(TextMode.CURRENT, vital(45, 99), new Preview(40, 40, 0, false)));
		assertEquals("+30 max", BarText.change(TextMode.CURRENT, vital(45, 99), new Preview(75, 75, 0, true)));
		assertEquals("+10%", BarText.change(TextMode.PERCENT, vital(35, 70), new Preview(42, 42, 0, false)));
		assertEquals("all wasted", "", BarText.change(TextMode.CURRENT, vital(99, 99), new Preview(99, 99, 20, false)));
	}

	@Test
	public void missingGoesDownWhenHealed()
	{
		assertEquals("-32", BarText.change(TextMode.MISSING, vital(45, 99), new Preview(77, 77, 0, false)));
		assertEquals("stops at none missing", "-4", BarText.change(TextMode.MISSING, vital(95, 99), new Preview(121, 121, 0, false)));
		assertEquals("+5", BarText.change(TextMode.MISSING, vital(45, 99), new Preview(40, 40, 0, false)));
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
