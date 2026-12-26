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

		PrayerClock.Tick tick(boolean flicked)
		{
			if (effect > 0 && before > 0 && !flicked)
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
				.resistance(resistance).flicked(flicked).regenLeft(regenLeft).mayHaveDrunk(drunk).build();
		}

		void drinkRegeneration()
		{
			regenLeft = 66;
			regenIn = PrayerClock.REGEN_TICKS;
		}

		/** Ticks until empty if nothing changes. */
		int ticksLeft()
		{
			Server copy = new Server();
			copy.counter = counter;
			copy.points = points;
			copy.level = level;
			copy.effect = effect;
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

	private static int shown(PrayerClock clock, Server server, long now)
	{
		return clock.time(server.effect, now).getTicks();
	}

	@Test
	public void withinOneTickAfterTheFirstDrainedPoint()
	{
		// Independent runs, side by side because there are many
		IntStream.range(0, 3000).parallel().forEach(run ->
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
				int error = Math.abs(time.getTicks() - server.ticksLeft());
				assertTrue("lost the counter", clock.mayBe(server.counter));
				if (server.points < start)
				{
					assertTrue("not exact after a drained point", time.isExact());
					// One tick of real error, one more while the shown time catches up
					assertTrue("off by " + error, error <= 2);
				}
				else
				{
					assertTrue("off by " + error, error <= onePoint);
				}
				now += TICK;
				clock.tick(server.tick(false), now);
			}
			assertFalse(clock.time(server.effect, now).isDraining());
		});
	}

	@Test
	public void neverLosesTheCounterWhateverHappens()
	{
		Random random = new Random(2);
		int ticks = 0;
		int narrow = 0;
		for (int run = 0; run < 2000; run++)
		{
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
				PrayerClock.Tick seen = server.tick(flicked);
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
				assertTrue("run " + run + " tick " + i, clock.mayBe(server.counter));
				ticks++;
				narrow += clock.uncertainty() <= 38 ? 1 : 0;
			}
		}
		assertTrue("known closely only " + narrow + " of " + ticks, narrow > ticks * 0.6);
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
				assertTrue(clock.mayBe(server.counter));
			}
			assertTrue(clock.time(12, 0).isExact());
		}
	}

	@Test
	public void regenerationPotionIsCounted()
	{
		Random random = new Random(4);
		for (int run = 0; run < 300; run++)
		{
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
				int left = server.ticksLeft();
				int error = Math.abs(shown(clock, server, now) - left);
				// An off-by-one can push the end past one more regenerated point
				int allowed = 2 + 2 * (server.resistance / server.effect + 1);
				assertTrue("off by " + error + " of " + left, error <= allowed);
			}
		}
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
		Server server = new Server();
		server.effect = 12;
		server.points = 50;
		PrayerClock clock = new PrayerClock();
		for (int i = 0; i < 14; i++)
		{
			clock.tick(server.tick(false), i * TICK);
		}
		server.points = 99;
		server.counter = 0;
		clock.tick(PrayerClock.Tick.builder().points(99).level(99).effect(12).resistance(60)
			.restoredByScenery(true).build(), 14 * TICK);
		for (int i = 15; i < 30; i++)
		{
			clock.tick(server.tick(false), i * TICK);
			assertTrue(clock.mayBe(server.counter));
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
