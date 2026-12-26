package com.barwright.ui;

import com.barwright.BarwrightConfig;
import javax.inject.Inject;
import javax.inject.Singleton;

/** Holds the current {@link Appearance}. Rebuilt on any thread, read by the client thread. */
@Singleton
public class AppearanceStore
{
	private final BarwrightConfig config;
	private volatile Appearance current;
	/** Set while many settings are written at once. */
	private volatile boolean paused;

	@Inject
	AppearanceStore(BarwrightConfig config)
	{
		this.config = config;
	}

	Appearance get()
	{
		return current;
	}

	public synchronized void rebuild()
	{
		if (!paused)
		{
			current = new Appearance(config);
		}
	}

	/** Runs a change of many settings, then rebuilds once. */
	void batch(Runnable change)
	{
		paused = true;
		try
		{
			change.run();
		}
		finally
		{
			paused = false;
			rebuild();
		}
	}
}
