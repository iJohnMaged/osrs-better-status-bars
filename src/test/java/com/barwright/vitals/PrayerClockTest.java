package com.barwright.vitals;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.util.Random;
import java.util.stream.IntStream;
import org.junit.Test;

public class PrayerClockTest
{
	private static final long TICK = 600_000_000L;
	private static final int[] EFFECTS = {1, 2, 6, 12, 24, 36, 38};

	/** The game's side, by the wiki's rules. */
	private static class Server
	{
		int counter;
		int points = 99;
		int level = 99;
		int effect;
		int resistance = 60;
		int regenLeft;
		int regenIn;
		private int before;
		/** A flick that arrived too late for the last tick. */
		boolean flickWaiting;

		PrayerClock.Tick tick(boolean flicked)
		{
			return tick(flicked, false);
		}

		/** The player flicked since the last tick; when late, it only counts in the next one. */
		PrayerClock.Tick tick(boolean flicked, boolean late)
		{
			boolean free = flickWaiting || flicked && !late;
			flickWaiting = flicked && late;
			if (effect > 0 && before > 0 && !free)
			{
				counter += effect;
				while (counter > resistance && points > 0)
				{
					counter -= resistance;
					points--;
				}
			}
			if (regenLeft > 0 && --regenIn == 0)
			{
				regenIn = PrayerClock.REGEN_TICKS;
				regenLeft--;
				points = points < level ? points + 1 : points;
			}
			if (points == 0)
			{
				effect = 0;
			}
			before = effect;
			return seen(flicked);
		}

		PrayerClock.Tick seen(boolean flicked)
		{
			return seen(flicked, false);
		}

		PrayerClock.Tick drunk(boolean flicked)
		{
			return seen(flicked, true);
		}

		private PrayerClock.Tick seen(boolean flicked, boolean drunk)
		{
			return PrayerClock.Tick.builder().points(points).level(level).effect(effect)
				.resistance(resistance).flicked(flicked).regenLeft(regenLeft).inventoryChanged(drunk).build();
		}

		void drinkRegeneration()
		{
			regenLeft = 66;
			regenIn = PrayerClock.REGEN_TICKS;
		}

		/** Less the drain effect when a free tick is on its way, as the clock counts it. */
		int effectiveCounter()
		{
			return flickWaiting && before > 0 ? counter - before : counter;
		}

		/** Ticks until empty if nothing changes. */
		int ticksLeft()
		{
			Server copy = new Server();
			copy.counter = counter;
			copy.points = points;
			copy.level = level;
			copy.effect = effect;
			copy.flickWaiting = flickWaiting;
			copy.before = before;
			copy.resistance = resistance;
			copy.regenLeft = regenLeft;
			copy.regenIn = regenIn;
			int ticks = 0;
			while (copy.points > 0)
			{
				copy.tick(false);
				ticks++;
			}
			return ticks;
		}
	}

	/** Largest error seen in what is shown, in ticks, and how often it was called exact. */
	private static class Errors
	{
		private int exact;
		private int exactTicks;
		private int ticks;

		synchronized void add(PrayerTime time, Server server)
		{
			ticks++;
			if (time.isExact())
			{
				exactTicks++;
				exact = Math.max(exact, Math.abs(time.getTicks() - server.ticksLeft()));
			}
		}

		void check(String what, int allowed, double exactShare)
		{
			String measured = what + ": up to " + exact + " ticks off, exact " + 100L * exactTicks / ticks + "% of the time";
			assertTrue(measured, exact <= allowed);
			assertTrue(measured, exactTicks >= ticks * exactShare);
		}
	}

	private static int shown(PrayerClock clock, Server server, long now)
	{
		return clock.time(server.effect, now).getTicks();
	}

	@Test
	public void closeAfterTheFirstDrainedPoint()
	{
		Errors errors = new Errors();
		// Independent runs, side by side because there are many
		IntStream.range(0, 1000).parallel().forEach(run ->
		{
			Random random = new Random(run);
			Server server = new Server();
			server.resistance = 60 + 2 * random.nextInt(60);
			server.counter = random.nextInt(server.resistance + 1);
			server.points = 2 + random.nextInt(98);
			server.effect = EFFECTS[random.nextInt(EFFECTS.length)];
			PrayerClock clock = new PrayerClock();
			long now = 0;
			int start = server.points;
			clock.tick(server.tick(false), now);
			int onePoint = server.resistance / server.effect + 1;
			while (server.points > 0)
			{
				PrayerTime time = clock.time(server.effect, now);
				assertTrue("lost the counter", clock.mayBe(server.counter));
				if (server.points < start)
				{
					assertTrue("not exact after a drained point", time.isExact());
				}
				int error = Math.abs(time.getTicks() - server.ticksLeft());
				assertTrue("off by " + error, error <= onePoint);
				errors.add(time, server);
				now += TICK;
				clock.tick(server.tick(false), now);
			}
			assertFalse(clock.time(server.effect, now).isDraining());
		});
		errors.check("steady", 2, 0.9);
	}

	@Test
	public void neverLosesTheCounterWhateverHappens()
	{
		whateverHappens(0);
		whateverHappens(15);
		whateverHappens(50);
	}

	private static void whateverHappens(int latePercent)
	{
		Errors errors = new Errors();
		IntStream.range(0, 500).parallel().forEach(run ->
		{
			Random random = new Random(run);
			Server server = new Server();
			server.counter = random.nextInt(61);
			PrayerClock clock = new PrayerClock();
			long now = 0;
			clock.tick(server.tick(false), now);
			for (int i = 0; i < 400; i++)
			{
				boolean flicked = false;
				switch (random.nextInt(40))
				{
					case 0:
						server.effect = EFFECTS[random.nextInt(EFFECTS.length)];
						break;
					case 1:
						server.effect = 0;
						break;
					case 2:
						server.resistance = 60 + 2 * random.nextInt(60);
						break;
					case 3:
						flicked = server.effect > 0;
						break;
					default:
				}
				PrayerClock.Tick seen = server.tick(flicked, random.nextInt(100) < latePercent);
				if (random.nextInt(60) == 0)
				{
					// A potion
					server.points = Math.min(99, server.points + 32);
					seen = server.drunk(flicked);
				}
				if (server.points < 10)
				{
					server.points = 99;
					seen = server.drunk(flicked);
				}
				now += TICK;
				clock.tick(seen, now);
				if (server.effect > 0)
				{
					assertTrue("run " + run + " tick " + i, clock.mayBe(server.effectiveCounter()));
					errors.add(clock.time(server.effect, now), server);
				}
			}
		});
		errors.check("anything, " + latePercent + "% late flicks", 2, 0.6);
	}

	@Test
	public void flickingEveryTickOrOften()
	{
		for (int latePercent : new int[]{0, 15, 50})
		{
			for (int flickPercent : new int[]{30, 100})
			{
				Errors errors = new Errors();
				IntStream.range(0, 400).parallel().forEach(run ->
				{
					Random random = new Random(run);
					Server server = new Server();
					server.effect = EFFECTS[random.nextInt(EFFECTS.length)];
					server.resistance = 60 + 2 * random.nextInt(40);
					server.counter = random.nextInt(61);
					PrayerClock clock = new PrayerClock();
					clock.tick(server.tick(false), 0);
					for (int i = 1; i < 400 && server.points > 1; i++)
					{
						// Some plain draining first, so there is something to be exact about
						boolean flicked = i > 100 && random.nextInt(100) < flickPercent;
						clock.tick(server.tick(flicked, random.nextInt(100) < latePercent), i * TICK);
						assertTrue("run " + run + " tick " + i, clock.mayBe(server.effectiveCounter()));
						errors.add(clock.time(server.effect, i * TICK), server);
					}
				});
				// Flicking without a break never drains a point, so there may be nothing to go by
				errors.check("flicking " + flickPercent + "% of ticks, " + latePercent + "% late", 2, flickPercent == 100 ? 0 : 0.6);
			}
		}
	}

	@Test
	public void enemyDrainsDoNotUpsetTheCounter()
	{
		Random random = new Random(3);
		for (int run = 0; run < 500; run++)
		{
			Server server = new Server();
			server.effect = 12;
			server.counter = random.nextInt(61);
			PrayerClock clock = new PrayerClock();
			clock.tick(server.tick(false), 0);
			for (int i = 1; i < 200 && server.points > 20; i++)
			{
				PrayerClock.Tick seen = server.tick(false);
				if (i % 37 == 0)
				{
					// Bigger than any natural drain
					server.points -= 5;
					seen = server.seen(false);
				}
				clock.tick(seen, i * TICK);
				assertTrue(clock.mayBe(server.effectiveCounter()));
			}
			assertTrue(clock.time(12, 0).isExact());
		}
	}

	@Test
	public void regenerationPotionIsCounted()
	{
		int[] ticks = new int[4];
		for (int run = 0; run < 3000; run++)
		{
			Random random = new Random(run);
			Server server = new Server();
			server.points = 30 + random.nextInt(60);
			server.resistance = 60 + 2 * random.nextInt(20);
			server.effect = EFFECTS[2 + random.nextInt(EFFECTS.length - 2)];
			server.drinkRegeneration();
			PrayerClock clock = new PrayerClock();
			long now = 0;
			clock.tick(server.tick(false), now);
			for (int i = 0; i < 60 && server.points > 0; i++)
			{
				now += TICK;
				clock.tick(server.tick(false), now);
			}
			if (server.points > 0)
			{
				PrayerTime time = clock.time(server.effect, now);
				assertTrue(time.isExact());
				int error = Math.abs(time.getTicks() - server.ticksLeft());
				// Running dry one tick later can mean catching one more point first
				int onePoint = server.resistance / server.effect + 1;
				assertTrue("off by " + error, error <= 2 + onePoint);
				ticks[0]++;
				ticks[1] += error <= 2 ? 1 : 0;
				ticks[2] = Math.max(ticks[2], error);
			}
		}
		assertTrue(ticks[1] > ticks[0] * 0.9);
	}

	@Test
	public void sixTicksForTheFirstPointThenFive()
	{
		// Protection prayer, no bonus, empty counter: 12 a tick must exceed 60
		Server server = new Server();
		server.points = 2;
		server.effect = 12;
		server.tick(false);
		assertEquals(11, server.ticksLeft());
	}

	@Test
	public void loginForgets()
	{
		Server server = new Server();
		server.effect = 24;
		PrayerClock clock = new PrayerClock();
		for (int i = 0; i < 20; i++)
		{
			clock.tick(server.tick(false), i * TICK);
		}
		assertTrue(clock.time(24, 19 * TICK).isExact());
		clock.reset();
		assertFalse(clock.time(24, 19 * TICK).isDraining());
		clock.tick(server.tick(false), 20 * TICK);
		assertFalse(clock.time(24, 20 * TICK).isExact());
	}

	@Test
	public void altarEmptiesTheCounter()
	{
		for (boolean itemsMoved : new boolean[]{false, true})
		{
			Errors errors = new Errors();
			for (int effect : EFFECTS)
			{
				for (int before = 30; before < 60; before++)
				{
					for (boolean freeTick : new boolean[]{false, true})
					{
						Server server = new Server();
						server.effect = effect;
						server.points = 60;
						PrayerClock clock = new PrayerClock();
						int i = 0;
						for (; i < before; i++)
						{
							clock.tick(server.tick(false), i * TICK);
						}
						server.tick(false);
						server.points = 99;
						server.counter = 0;
						server.flickWaiting = freeTick;
						clock.tick(itemsMoved ? server.drunk(false) : server.seen(false), i * TICK);
						for (int end = i + 40; i < end; )
						{
							assertTrue(clock.mayBe(server.effectiveCounter()));
							errors.add(clock.time(server.effect, i * TICK), server);
							i++;
							clock.tick(server.tick(false), i * TICK);
						}
					}
				}
			}
			errors.check("after an altar" + (itemsMoved ? " as items moved" : ""), 2, itemsMoved ? 0.3 : 1);
		}
	}

	@Test
	public void countsDownSmoothlyThroughUnevenTicks()
	{
		Random random = new Random(5);
		Server server = new Server();
		server.effect = 12;
		PrayerClock clock = new PrayerClock();
		long now = 0;
		// Past the first drained point, after which nothing should jump
		for (int i = 0; i < 10; i++)
		{
			clock.tick(server.tick(false), now);
			now += TICK;
		}
		clock.tick(server.tick(false), now);
		long previous = clock.time(12, now).getMillis();
		for (int i = 0; i < 300; i++)
		{
			long length = TICK + (random.nextInt(161) - 80) * 1_000_000L;
			for (long at = 0; at < length; at += 7_000_000L)
			{
				long shown = clock.time(12, now + at).getMillis();
				assertTrue("went up", shown <= previous);
				assertTrue("jumped by " + (previous - shown), previous - shown <= 200);
				previous = shown;
			}
			now += length;
			clock.tick(server.tick(false), now);
		}
	}

	@Test
	public void catchesUpEvenAtVeryHighFrameRates()
	{
		Server server = new Server();
		server.effect = 12;
		PrayerClock clock = new PrayerClock();
		clock.tick(server.tick(false), 0);
		long start = clock.time(12, 0).getMillis();
		long end = start;
		for (long at = 0; at <= TICK; at += 300_000L)
		{
			end = clock.time(12, at).getMillis();
		}
		assertTrue("moved " + (start - end), start - end >= 590);
	}

	@Test
	public void aClickShowsBeforeTheServerAnswers()
	{
		Server server = new Server();
		PrayerClock clock = new PrayerClock();
		clock.tick(server.tick(false), 0);
		assertFalse(clock.time(0, 0).isDraining());
		int clicked = clock.time(12, 0).getTicks();
		server.effect = 12;
		clock.tick(server.tick(false), TICK);
		assertEquals(clicked - 1, clock.time(12, TICK).getTicks());
	}

	@Test
	public void timeAtMorePoints()
	{
		Server server = new Server();
		server.points = 40;
		server.effect = 12;
		PrayerClock clock = new PrayerClock();
		clock.tick(server.tick(false), 0);
		int now = clock.time(12, 0).getTicks();
		assertEquals(now + 10 * 5, clock.timeAt(50, 12, 0).getTicks());
		assertEquals(now, clock.timeAt(40, 12, 0).getTicks());
		assertEquals(0, clock.timeAt(0, 12, 0).getMillis());
	}
}
