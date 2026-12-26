package com.barwright.ui;

/** Slides a value towards its target at the same speed on any frame rate. */
class Smoother
{
	private static final double TIME_CONSTANT_MILLIS = 110;
	/** After a longer break than this the bar was not on screen, so there is nothing to slide from. */
	private static final long RESTART_MILLIS = 500;
	private static final double CLOSE_ENOUGH = 0.002;

	private double value;
	private long last = Long.MIN_VALUE;

	double next(double target, long nowMillis, boolean smooth)
	{
		boolean restart = last == Long.MIN_VALUE || nowMillis - last > RESTART_MILLIS || nowMillis < last;
		if (!smooth || restart)
		{
			value = target;
		}
		else
		{
			value += (target - value) * (1 - Math.exp(-(nowMillis - last) / TIME_CONSTANT_MILLIS));
			if (Math.abs(target - value) < CLOSE_ENOUGH)
			{
				value = target;
			}
		}
		last = nowMillis;
		return value;
	}
}
