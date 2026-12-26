package com.barwright;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.barwright.ui.AppearanceStore;
import com.barwright.ui.BarwrightPanel;
import com.barwright.vitals.BarType;
import com.barwright.vitals.HoverPreview;
import com.barwright.vitals.VitalsTracker;
import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.input.KeyListener;
import net.runelite.client.input.KeyManager;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayManager;
import org.junit.Before;
import org.junit.Test;

public class BarwrightPluginLifecycleTest
{
	private final OverlayManager overlayManager = mock(OverlayManager.class);
	private final KeyManager keyManager = mock(KeyManager.class);
	private final ClientToolbar toolbar = mock(ClientToolbar.class);
	private final EventBus eventBus = mock(EventBus.class);
	private final ClientThread clientThread = mock(ClientThread.class);
	private final VitalsTracker tracker = mock(VitalsTracker.class);
	private final Client client = mock(Client.class);
	private final List<BooleanSupplier> waiting = new ArrayList<>();
	private final List<Overlay> overlays = new ArrayList<>();
	private final List<KeyListener> keyListeners = new ArrayList<>();
	private final BarwrightPlugin plugin = new BarwrightPlugin();

	@Before
	public void before()
	{
		ConfigManager configManager = mock(ConfigManager.class);
		when(configManager.getConfig(BarwrightConfig.class)).thenReturn(new BarwrightConfig()
		{
		});
		when(overlayManager.add(any())).thenAnswer(i -> overlays.add(i.getArgument(0)));
		when(overlayManager.remove(any())).thenAnswer(i -> overlays.remove((Overlay) i.getArgument(0)));
		doAnswer(i -> keyListeners.add(i.getArgument(0))).when(keyManager).registerKeyListener(any());
		doAnswer(i -> keyListeners.remove((KeyListener) i.getArgument(0))).when(keyManager).unregisterKeyListener(any());
		doAnswer(i -> waiting.add(i.getArgument(0))).when(clientThread).invoke(any(BooleanSupplier.class));
		when(client.getGameState()).thenReturn(GameState.LOGIN_SCREEN);

		Guice.createInjector(plugin, new AbstractModule()
		{
			@Override
			protected void configure()
			{
				bind(Client.class).toInstance(client);
				bind(ConfigManager.class).toInstance(configManager);
				bind(RuneLiteConfig.class).toInstance(mock(RuneLiteConfig.class));
				bind(SpriteManager.class).toInstance(mock(SpriteManager.class));
				bind(OverlayManager.class).toInstance(overlayManager);
				bind(KeyManager.class).toInstance(keyManager);
				bind(ClientToolbar.class).toInstance(toolbar);
				bind(EventBus.class).toInstance(eventBus);
				bind(ClientThread.class).toInstance(clientThread);
				bind(VitalsTracker.class).toInstance(tracker);
				bind(HoverPreview.class).toInstance(mock(HoverPreview.class));
				bind(AppearanceStore.class).toInstance(mock(AppearanceStore.class));
				bind(BarwrightPanel.class).toInstance(mock(BarwrightPanel.class));
			}
		}).injectMembers(plugin);
	}

	@Test
	public void readsTheGameOnlyOnceItHasLoaded()
	{
		when(client.getGameState()).thenReturn(GameState.STARTING);
		plugin.startUp();
		assertFalse("asks to be run again", waiting.get(0).getAsBoolean());
		verify(tracker, never()).reset();
		when(client.getGameState()).thenReturn(GameState.LOGIN_SCREEN);
		assertTrue(waiting.get(0).getAsBoolean());
		verify(tracker).reset();
		plugin.shutDown();
	}

	@Test
	public void stopUndoesStartAndItCanStartAgain()
	{
		for (int run = 1; run <= 2; run++)
		{
			plugin.startUp();
			assertEquals("every bar and the overhead prayers", BarType.values().length + 1, overlays.size());
			assertEquals(1, keyListeners.size());
			waiting.removeIf(BooleanSupplier::getAsBoolean);
			verify(tracker, times(run)).reset();
			verify(eventBus, times(run)).register(tracker);

			plugin.shutDown();
			assertTrue(overlays.isEmpty());
			assertTrue(keyListeners.isEmpty());
			verify(eventBus, times(run)).unregister(tracker);
			verify(toolbar, times(run)).removeNavigation(any());
		}
	}
}
