package com.barwright;

import com.barwright.ui.AppearanceStore;
import com.barwright.ui.BarOverlay;
import com.barwright.ui.BarPlacement;
import com.barwright.ui.BarwrightPanel;
import com.barwright.ui.DragKey;
import com.barwright.ui.OverheadPrayerOverlay;
import com.barwright.ui.SpriteCache;
import com.barwright.vitals.BarType;
import com.barwright.vitals.HoverPreview;
import com.barwright.vitals.VitalsTracker;
import com.google.inject.Provides;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Provider;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDependency;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.itemstats.ItemStatPlugin;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;

@PluginDescriptor(
	name = "Better Status Bars",
	description = "Movable, themed status bars with prayer time left and food/potion previews",
	tags = {"status", "bars", "hp", "health", "prayer", "run", "energy", "special", "attack", "vitals", "hud", "theme", "overhead"}
)
@PluginDependency(ItemStatPlugin.class)
public class BarwrightPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private EventBus eventBus;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private KeyManager keyManager;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private VitalsTracker tracker;

	@Inject
	private HoverPreview hover;

	@Inject
	private AppearanceStore appearance;

	@Inject
	private BarPlacement placement;

	@Inject
	private SpriteCache sprites;

	@Inject
	private DragKey dragKey;

	@Inject
	private OverheadPrayerOverlay overheadPrayers;

	@Inject
	private Provider<BarwrightPanel> panelProvider;

	private final List<BarOverlay> bars = new ArrayList<>();
	private BarwrightPanel panel;
	private NavigationButton navigation;

	@Provides
	BarwrightConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(BarwrightConfig.class);
	}

	/** Runs on the Swing thread. */
	@Override
	protected void startUp()
	{
		appearance.rebuild();
		clientThread.invoke(() ->
		{
			// Varbits cannot be read while the game is still loading
			if (client.getGameState().getState() < GameState.LOGIN_SCREEN.getState())
			{
				return false;
			}
			tracker.reset();
			return true;
		});
		eventBus.register(tracker);

		for (BarType type : BarType.values())
		{
			bars.add(new BarOverlay(type, client, tracker, hover, appearance, sprites, dragKey));
		}
		placement.setBars(new ArrayList<>(bars));
		for (BarOverlay bar : bars)
		{
			overlayManager.add(bar);
			placement.adoptSize(bar);
		}
		overlayManager.add(overheadPrayers);
		dragKey.setOnRelease(placement::finishDrags);
		keyManager.registerKeyListener(dragKey);

		panel = panelProvider.get();
		navigation = NavigationButton.builder()
			.tooltip("Better Status Bars")
			.icon(navigationIcon())
			.priority(8)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navigation);
	}

	@Override
	protected void shutDown()
	{
		clientToolbar.removeNavigation(navigation);
		navigation = null;
		panel = null;
		keyManager.unregisterKeyListener(dragKey);
		dragKey.focusLost();
		placement.finishDrags();
		overlayManager.remove(overheadPrayers);
		bars.forEach(overlayManager::remove);
		bars.clear();
		placement.setBars(new ArrayList<>());
		eventBus.unregister(tracker);
		clientThread.invoke(sprites::clear);
	}

	/** RuneLite's own reset of this plugin, also while it is off; RuneLite resets the settings. */
	@Override
	public void resetConfiguration()
	{
		placement.resetPositions();
	}

	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		placement.placeBars();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			// Icons may have been replaced since
			sprites.clear();
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (BarwrightConfig.GROUP.equals(event.getGroup()))
		{
			settingsChanged();
		}
		else
		{
			placement.onRuneLiteConfigChanged(event);
		}
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged event)
	{
		settingsChanged();
	}

	private void settingsChanged()
	{
		appearance.rebuild();
		SwingUtilities.invokeLater(() ->
		{
			if (panel != null)
			{
				panel.refresh();
			}
		});
	}

	private static BufferedImage navigationIcon()
	{
		BufferedImage icon = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = icon.createGraphics();
		Color[] colors = {new Color(214, 60, 55), new Color(60, 190, 200), new Color(230, 180, 60)};
		int[] widths = {13, 8, 11};
		for (int i = 0; i < colors.length; i++)
		{
			int y = 1 + i * 5;
			g.setColor(new Color(25, 22, 18));
			g.fillRect(0, y, 16, 4);
			g.setColor(colors[i]);
			g.fillRect(1, y + 1, widths[i], 2);
		}
		g.dispose();
		return icon;
	}
}
