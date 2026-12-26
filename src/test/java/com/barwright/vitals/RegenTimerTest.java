package com.barwright.vitals;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class RegenTimerTest
{
	private final RegenTimer timer = new RegenTimer();

	@Test
	public void unknownUntilSeen()
	{
		timer.advance(100);
		assertEquals(-1, timer.progress(100, 0), 0);
		timer.seen(100);
		timer.advance(100);
		assertEquals(0.015, timer.progress(100, 0.5), 1e-9);
	}

	@Test
	public void coincidencesDoNotMoveIt()
	{
		timer.restart(40);
		timer.seen(100);
		assertEquals(40, timer.ticks());
		timer.restart(98);
		timer.seen(100);
		assertEquals(0, timer.ticks());
	}

	@Test
	public void neverNegativeOrPastTheEnd()
	{
		timer.restart(-2);
		assertEquals(0, timer.progress(100, 0), 0);
		timer.restart(60);
		assertEquals(1, timer.progress(50, 0), 0);
	}
}
