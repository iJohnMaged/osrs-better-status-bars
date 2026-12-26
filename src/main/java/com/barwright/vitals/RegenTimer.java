package com.barwright.vitals;

/**
 * Follows something that happens every so many ticks. The game does not say how far along it
 * is, so nothing is reported until the timer has been seen starting over.
 */
final class RegenTimer
{
	/** A matching change this close to the expected tick moves the timer; others are coincidence. */
	private static final int TOLERANCE = 3;

	private int ticks;
	private boolean known;

	void forget()
	{
		known = false;
		ticks = 0;
	}

	void restart()
	{
		restart(0);
	}

	void restart(int at)
	{
		known = true;
		ticks = at;
	}

	int ticks()
	{
		return ticks;
	}

	boolean isKnown()
	{
		return known;
	}

	/** One tick later. */
	void advance(int period)
	{
		ticks = (ticks + 1) % period;
	}

	/** Something that looks like the regeneration just happened. */
	void seen(int period)
	{
		if (!known || ticks <= TOLERANCE || ticks >= period - TOLERANCE)
		{
			restart();
		}
	}

	/** 0 to 1, or -1 when unknown. partOfTick is how far the current tick has gone, 0 to 1. */
	double progress(int period, double partOfTick)
	{
		return known ? Math.min(1, Math.max(0, (ticks + partOfTick) / period)) : -1;
	}
}
