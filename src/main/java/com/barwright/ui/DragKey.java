package com.barwright.ui;

import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.util.HotkeyListener;

/** Knows whether RuneLite's key for moving overlays (Alt by default) is held. */
@Singleton
public class DragKey extends HotkeyListener
{
	private volatile boolean held;
	private volatile Runnable onRelease = () ->
	{
	};

	@Inject
	DragKey(RuneLiteConfig config)
	{
		super(config::dragHotkey);
	}

	/** @param onRelease run on the Swing thread after RuneLite has handled the release itself */
	public void setOnRelease(Runnable onRelease)
	{
		this.onRelease = onRelease;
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
		SwingUtilities.invokeLater(onRelease);
	}
}
