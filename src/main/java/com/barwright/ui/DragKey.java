package com.barwright.ui;

import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.util.HotkeyListener;

/** Knows whether RuneLite's key for moving overlays (Alt by default) is held. */
@Singleton
public class DragKey extends HotkeyListener
{
	private volatile boolean held;

	@Inject
	DragKey(RuneLiteConfig config)
	{
		super(config::dragHotkey);
	}

	boolean isHeld()
	{
		return held;
	}

	@Override
	public void hotkeyPressed()
	{
		held = true;
	}

	@Override
	public void hotkeyReleased()
	{
		held = false;
	}
}
