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
 *
 * <p>Turning prayers off and on again within a tick makes a tick free, but a click made late in
 * a tick only reaches the server in the next one. Both possibilities are followed until the
 * points tell them apart.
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
		/** The player turned all prayers off and on again since the last tick. */
		boolean flicked;
		/** Value of the regeneration potion's timer: points still to come. */
		int regenLeft;
		/** Something in the inventory changed, such as a potion being drunk. */
		boolean inventoryChanged;
	}

	/** The counter is somewhere in here, both ends included. */
	@Value
	private static class Range
	{
		int low;
		int high;

		static Range join(Range a, Range b)
		{
			if (a == null || b == null)
			{
				return a == null ? b : a;
			}
			return new Range(Math.min(a.low, b.low), Math.max(a.high, b.high));
		}

		Range plus(int amount)
		{
			return new Range(low + amount, high + amount);
		}

		int leastDrain(int resistance)
		{
			return Math.max(0, (low - 1) / resistance);
		}

		int mostDrain(int resistance)
		{
			return Math.max(0, (high - 1) / resistance);
		}

		/** What is left of the range after a tick that drained exactly this many points, or null. */
		Range drained(int points, int charge, int resistance)
		{
			if (charge == 0)
			{
				return points == 0 ? this : null;
			}
			Range charged = plus(charge);
			if (points < charged.leastDrain(resistance) || points > charged.mostDrain(resistance))
			{
				return null;
			}
			return new Range(
				Math.max(charged.low - points * resistance, points > 0 ? 1 : 0),
				Math.min(charged.high - points * resistance, resistance));
		}

		/** The same when something else moved the points too, so the drain cannot be read from them. */
		Range drainedUnseen(int charge, int resistance)
		{
			if (charge == 0)
			{
				return this;
			}
			Range charged = plus(charge);
			int most = charged.mostDrain(resistance);
			return new Range(
				most == 0 ? charged.low : Math.max(charged.low - most * resistance, 0),
				Math.min(charged.high - charged.leastDrain(resistance) * resistance, resistance));
		}
	}

	/** The counter if no free tick is still to come. */
	private Range settled = new Range(0, 0);
	/** The counter if the last flick was too late and makes the coming tick free; null if none was. */
	private Range late;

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
			forgetCounter(now);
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
		// The first tick with prayers on is free
		int charge = last.effect > 0 ? now.effect : 0;
		int drop = last.points + regenerated - now.points;
		boolean filled = now.points >= now.level;
		int mostDrain = Range.join(settled, late).plus(charge).mostDrain(now.resistance);

		// Topped up to full in a tick a point may have drained in, the points say nothing
		boolean hidden = filled && now.inventoryChanged && drop == 0 && charge > 0 && mostDrain > 0;
		boolean moved = hidden || drop < 0 || drop > (charge > 0 ? mostDrain : 0);
		step(charge, moved ? -1 : drop, now);
		if (settled == null)
		{
			// A point that had to drain did not
			forgetCounter(now);
			return;
		}

		if (drop == mostDrain + 1 && charge > 0)
		{
			// Either something took a single point, or the counter was further along than thought
			settled = Range.join(settled, new Range(1, now.effect));
		}
		else if (drop < -1 && filled)
		{
			// Altars and pools empty the counter, and are said to give one more free tick. Potions
			// leave it alone; when the inventory changed too, it can be either
			Range emptied = new Range(-now.effect, now.effect);
			settled = now.inventoryChanged ? Range.join(settled, emptied) : emptied;
			late = now.inventoryChanged ? late : null;
		}
	}

	/** Moves both possibilities one tick on. A negative drop means the points say nothing. */
	private void step(int charge, int drop, Tick now)
	{
		Range before = settled;
		Range beforeLate = late;
		late = null;
		// A flick that was late last tick makes this one free
		Range free = beforeLate == null ? null : after(beforeLate, 0, drop, now);
		if (now.flicked && charge > 0)
		{
			settled = Range.join(free, after(before, 0, drop, now));
			late = Range.join(free, after(before, charge, drop, now));
			if (settled == null)
			{
				// Only a late flick fits the points; keep one range that is always there
				settled = late;
			}
		}
		else
		{
			settled = Range.join(free, after(before, charge, drop, now));
		}
	}

	private static Range after(Range range, int charge, int drop, Tick now)
	{
		return drop < 0 ? range.drainedUnseen(charge, now.resistance) : range.drained(drop, charge, now.resistance);
	}

	private void forgetCounter(Tick now)
	{
		settled = new Range(0, now.resistance);
		late = now.flicked ? settled : null;
	}

	/** The range as it matters for what is to come: a free tick ahead is as good as a lower counter. */
	private Range effective()
	{
		return late == null ? settled : Range.join(settled, late.plus(-last.effect));
	}

	/**
	 * Time left right now.
	 *
	 * @param effect drain effect of the prayers on screen, which may be a click ahead of the server
	 */
	PrayerTime time(int effect, long nanos)
	{
		if (last == null || last.points <= 0 || effect <= 0 && last.effect <= 0)
		{
			jump = true;
			return PrayerTime.NOT_DRAINING;
		}
		if (effect <= 0)
		{
			// Clicked off, maybe only for a moment. Stand still until a tick settles it
			return jump ? PrayerTime.NOT_DRAINING : result(shownMillis, shownEffect);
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
		// Prayers clicked off a moment ago: time() still shows the ones from before
		effect = effect > 0 ? effect : shownEffect;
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
		boolean exact = uncertainty() <= 2 * effect;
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
		Range range = effective();
		int counter = Math.floorDiv(range.low + range.high, 2);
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
		Range range = effective();
		return range.high - range.low;
	}

	/** Whether the hidden counter can be this, less the drain effect if the coming tick is free. */
	boolean mayBe(int counter)
	{
		Range range = effective();
		return counter >= range.low && counter <= range.high;
	}
}
