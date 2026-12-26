package com.barwright.vitals;

import java.util.concurrent.TimeUnit;
import lombok.Builder;
import lombok.Value;

/**
 * Works out when prayer points run out.
 *
 * <p>The game keeps a hidden counter. Every tick it grows by the drain effect of the active
 * prayers; each time it passes the drain resistance, one point is lost and the resistance is
 * taken off. The first tick after prayers come on is free. The counter itself is never sent to
 * the client, so this keeps the range it must be in. The range starts one point wide and
 * shrinks to about one tick when a drained point is seen.
 */
final class PrayerClock
{
	static final int TICK_MILLIS = 600;
	/** Ticks between the points given by a prayer regeneration potion. */
	static final int REGEN_TICKS = 12;
	/** Changes smaller than this are network jitter or rounding: slide, do not jump. */
	private static final int JITTER_MILLIS = 2 * TICK_MILLIS;
	/** How much faster than real time the shown time may run to catch up. */
	private static final int CATCH_UP = 3;

	/** Everything seen at the end of one game tick. */
	@Value
	@Builder
	static class Tick
	{
		int points;
		/** Real prayer level; regeneration stops there. */
		int level;
		/** Sum of the active prayers' drain effects, as the server sees them. */
		int effect;
		int resistance;
		/** All prayers went off and on again within the tick, which makes it free. */
		boolean flicked;
		/** Value of the regeneration potion's timer: points still to come. */
		int regenLeft;
		/** Points went up without anything in the inventory changing: an altar or pool. */
		boolean restoredByScenery;
		/** Something in the inventory changed, so a potion may have hidden a drained point. */
		boolean mayHaveDrunk;
	}

	/** The counter is somewhere in here, both ends included. */
	private int low;
	private int high;

	private Tick last;
	private int regenPhase;
	private long tickNanos;

	private int ticksLeft;

	/** What the shown time was worked out for; a change here is a real change, not jitter. */
	private int shownEffect;
	private boolean jump = true;
	private long shownMillis;
	private long shownNanos;

	/** Forget everything, such as on login or world hop. */
	void reset()
	{
		last = null;
		regenPhase = 0;
		jump = true;
		shownEffect = 0;
	}

	void tick(Tick now, long nanos)
	{
		boolean regenerated = last != null && now.regenLeft == last.regenLeft - 1;
		if (regenerated || now.regenLeft == 0 || last == null || now.regenLeft > last.regenLeft)
		{
			regenPhase = 0;
		}
		else
		{
			regenPhase = Math.min(regenPhase + 1, REGEN_TICKS - 1);
		}

		if (last == null || now.points <= 0 || last.points <= 0)
		{
			forgetCounter(now.resistance);
		}
		else
		{
			follow(now, regenerated && last.points < last.level ? 1 : 0);
		}

		if (last == null || last.effect != now.effect || last.resistance != now.resistance
			|| now.points > last.points || now.regenLeft > last.regenLeft)
		{
			jump = true;
		}
		last = now;
		tickNanos = nanos;
		ticksLeft = ticksUntilEmpty(now.points, now.effect);
	}

	private void follow(Tick now, int regenerated)
	{
		// The first tick with prayers on is free, and so is one where they were flicked
		int charge = last.effect > 0 && !now.flicked ? now.effect : 0;
		int resistance = now.resistance;
		int drop = last.points + regenerated - now.points;
		low += charge;
		high += charge;
		int leastDrain = charge == 0 ? 0 : drained(low, resistance);
		int mostDrain = charge == 0 ? 0 : drained(high, resistance);

		if (now.mayHaveDrunk && now.points >= now.level && drop == 0 && mostDrain > 0)
		{
			// Filled to the top in the tick a point was due: it may or may not have drained
			low = Math.max(low - mostDrain * resistance, 0);
			high = Math.min(high, resistance);
		}
		else if (drop >= leastDrain && drop <= mostDrain)
		{
			if (charge > 0)
			{
				low = Math.max(low - drop * resistance, drop > 0 ? 1 : 0);
				high = Math.min(high - drop * resistance, resistance);
			}
		}
		else if (drop < 0 || drop > mostDrain)
		{
			// A potion or an enemy moved the points; the counter only had its normal drain
			low = Math.max(low - mostDrain * resistance, 0);
			high = high - leastDrain * resistance;
			if (charge > 0)
			{
				high = Math.min(high, resistance);
			}
			if (now.restoredByScenery && drop < 0)
			{
				// Altars and pools empty the counter and are said to give one more free tick
				low = -now.effect;
			}
		}
		else
		{
			// A point that had to drain did not
			forgetCounter(resistance);
		}
		if (low > high)
		{
			forgetCounter(resistance);
		}
	}

	private void forgetCounter(int resistance)
	{
		low = 0;
		high = resistance;
	}

	private static int drained(int counter, int resistance)
	{
		return Math.max(0, (counter - 1) / resistance);
	}

	/**
	 * Time left right now.
	 *
	 * @param effect drain effect of the prayers on screen, which may be a click ahead of the server
	 */
	PrayerTime time(int effect, long nanos)
	{
		if (last == null || last.points <= 0 || effect <= 0)
		{
			jump = true;
			return PrayerTime.NOT_DRAINING;
		}

		long target = Math.max(0, (long) ticksShown(effect) * TICK_MILLIS - sinceTick(nanos));
		if (jump || effect != shownEffect || Math.abs(target - shownMillis) > JITTER_MILLIS)
		{
			shownMillis = target;
		}
		else if (target < shownMillis)
		{
			long passed = TimeUnit.NANOSECONDS.toMillis(nanos - shownNanos);
			shownMillis = Math.max(target, shownMillis - CATCH_UP * passed);
			if (passed == 0)
			{
				// Keep the time of the last move, or very short frames would never add up
				return result(shownMillis, effect);
			}
		}
		jump = false;
		shownEffect = effect;
		shownNanos = nanos;
		return result(shownMillis, effect);
	}

	/** Time left if points became this many right now. */
	PrayerTime timeAt(int points, int effect, long nanos)
	{
		PrayerTime now = time(effect, nanos);
		if (!now.isDraining())
		{
			return now;
		}
		if (points <= 0)
		{
			return result(0, effect);
		}
		// Moves with the shown time, so the two never drift apart
		long difference = ticksUntilEmpty(points, effect) - ticksUntilEmpty(last.points, effect);
		return result(Math.max(0, now.getMillis() + difference * TICK_MILLIS), effect);
	}

	private PrayerTime result(long millis, int effect)
	{
		// Within two ticks either way
		boolean exact = high - low <= 2 * effect;
		return new PrayerTime(true, millis, (int) ((millis + TICK_MILLIS - 1) / TICK_MILLIS), exact);
	}

	private int ticksShown(int effect)
	{
		if (effect == last.effect)
		{
			return ticksLeft;
		}
		// Clicked since the last tick. Coming from nothing, the coming tick is free
		return ticksUntilEmpty(last.points, effect) + (last.effect == 0 ? 1 : 0);
	}

	private long sinceTick(long nanos)
	{
		return Math.max(0, Math.min(TICK_MILLIS, TimeUnit.NANOSECONDS.toMillis(nanos - tickNanos)));
	}

	private int ticksUntilEmpty(int points, int effect)
	{
		if (points <= 0 || effect <= 0)
		{
			return 0;
		}
		int counter = (low + high) / 2;
		int resistance = last.resistance;
		int ticks = 0;
		if (last.regenLeft > 0)
		{
			// Points come and go; walk through it until the potion ends
			int grants = last.regenLeft;
			int untilGrant = REGEN_TICKS - regenPhase;
			while (grants > 0)
			{
				ticks++;
				counter += effect;
				while (counter > resistance)
				{
					counter -= resistance;
					if (--points == 0)
					{
						return ticks;
					}
				}
				if (--untilGrant == 0)
				{
					untilGrant = REGEN_TICKS;
					grants--;
					if (points < last.level)
					{
						points++;
					}
				}
			}
		}
		return ticks + (points * resistance - counter) / effect + 1;
	}

	/** Width of the range the hidden counter is known to be in. */
	int uncertainty()
	{
		return high - low;
	}

	boolean mayBe(int counter)
	{
		return counter >= low && counter <= high;
	}
}
