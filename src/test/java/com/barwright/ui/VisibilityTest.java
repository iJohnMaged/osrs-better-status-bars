package com.barwright.ui;

import static com.barwright.ui.Fixtures.vital;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import com.barwright.options.ShowWhen;
import com.barwright.vitals.Condition;
import com.barwright.vitals.Vital;
import org.junit.Test;

public class VisibilityTest
{
	private static final Vital FULL = vital(99, 99);
	private static final Vital HURT = vital(50, 99);
	private static final Vital ACTIVE = new Vital(99, 99, 1, true, Condition.NONE, -1);

	@Test
	public void rules()
	{
		assertTrue(Visibility.needed(ShowWhen.ALWAYS, FULL, false));
		assertFalse(Visibility.needed(ShowWhen.NOT_FULL, FULL, false));
		assertFalse("boosted counts as full", Visibility.needed(ShowWhen.NOT_FULL, vital(110, 99), false));
		assertTrue(Visibility.needed(ShowWhen.NOT_FULL, HURT, false));
		assertFalse(Visibility.needed(ShowWhen.ACTIVE, HURT, false));
		assertTrue(Visibility.needed(ShowWhen.ACTIVE, ACTIVE, false));
		assertTrue(Visibility.needed(ShowWhen.NOT_FULL_OR_ACTIVE, ACTIVE, false));
		assertTrue(Visibility.needed(ShowWhen.LOW, HURT, true));
		assertFalse(Visibility.needed(ShowWhen.LOW, HURT, false));
	}

	@Test
	public void lowThresholdIncludesItsOwnValueAndZeroIsOff()
	{
		assertTrue(Visibility.low(25, vital(25, 100)));
		assertFalse(Visibility.low(25, vital(26, 100)));
		assertFalse(Visibility.low(0, vital(0, 100)));
	}

	@Test
	public void staysUpForTheDelay()
	{
		Visibility visibility = new Visibility();
		assertFalse("never needed", visibility.visible(false, 1000, 3));
		assertTrue(visibility.visible(true, 2000, 3));
		assertTrue(visibility.visible(false, 4999, 3));
		assertFalse(visibility.visible(false, 5000, 3));
		assertTrue(visibility.visible(true, 6000, 0));
		assertFalse(visibility.visible(false, 6001, 0));
	}

	@Test
	public void smootherSlidesThenSettles()
	{
		Smoother smoother = new Smoother();
		assertEquals("first value is not slid to", 0.5, smoother.next(0.5, 1000, true), 0);
		double step = smoother.next(1, 1020, true);
		assertTrue(step > 0.5 && step < 1);
		for (int t = 1040; t < 2500; t += 20)
		{
			step = smoother.next(1, t, true);
		}
		assertEquals(1, step, 0);
		assertEquals("off jumps", 0.2, smoother.next(0.2, 2510, false), 0);
		assertEquals("back on screen jumps", 0.9, smoother.next(0.9, 9000, true), 0);
	}
}
