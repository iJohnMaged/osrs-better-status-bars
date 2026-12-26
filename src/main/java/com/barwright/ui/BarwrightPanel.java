package com.barwright.ui;

import com.barwright.BarwrightConfig;
import com.barwright.theme.Theme;
import com.barwright.vitals.BarType;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

/** Side panel: theme gallery and setup tools. Create and use on the Swing thread. */
public class BarwrightPanel extends PluginPanel
{
	private static final String MAIN_TARGET = "All bars";
	private static final Color ERROR = new Color(255, 110, 90);

	private final BarwrightConfig config;
	private final ConfigManager configManager;
	private final SetupCodec setups;
	private final BarPlacement placement;

	private final JComboBox<String> target = new JComboBox<>();
	private final JLabel message = new JLabel(" ");
	private final List<ThemeCard> cards = new ArrayList<>();

	@Inject
	BarwrightPanel(BarwrightConfig config, ConfigManager configManager, SetupCodec setups, BarPlacement placement)
	{
		this.config = config;
		this.configManager = configManager;
		this.setups = setups;
		this.placement = placement;

		setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setLayout(new GridBagLayout());
		GridBagConstraints c = new GridBagConstraints();
		c.gridx = 0;
		c.gridy = 0;
		c.weightx = 1;
		c.fill = GridBagConstraints.HORIZONTAL;
		c.insets = new Insets(0, 0, 8, 0);

		JLabel title = new JLabel("Better Status Bars");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		add(title, c);

		c.gridy++;
		add(tools(), c);

		c.gridy++;
		message.setFont(FontManager.getRunescapeSmallFont());
		add(message, c);

		c.gridy++;
		target.addItem(MAIN_TARGET);
		for (BarType type : BarType.values())
		{
			target.addItem(type.getLabel() + " only");
		}
		target.setToolTipText("Which bar a theme you click is for");
		target.addActionListener(e -> refresh());
		add(target, c);

		c.insets = new Insets(0, 0, 6, 0);
		for (Theme theme : Theme.values())
		{
			ThemeCard card = new ThemeCard(theme, this::pick);
			cards.add(card);
			c.gridy++;
			add(card, c);
		}
		refresh();
	}

	private JPanel tools()
	{
		JPanel tools = new JPanel(new GridLayout(2, 2, 4, 4));
		tools.setBackground(ColorScheme.DARK_GRAY_COLOR);
		tools.add(button("Copy setup", "Copy all settings as text to share or back up. Bar positions are not included.", this::copy));
		tools.add(button("Paste setup", "Replace all settings with a copied setup.", this::paste));
		tools.add(button("Reset positions", "Put every bar back in the starting layout.", () ->
		{
			placement.resetPositions();
			say("Bars are back in the starting layout.", false);
		}));
		tools.add(button("Reset all", "Set every Better Status Bars setting back to default.", this::resetAll));
		return tools;
	}

	private static JButton button(String text, String tooltip, Runnable action)
	{
		JButton button = new JButton(text);
		button.setFont(FontManager.getRunescapeSmallFont());
		button.setMargin(new Insets(4, 2, 4, 2));
		button.setToolTipText(tooltip);
		button.setFocusable(false);
		button.addActionListener(e -> action.run());
		return button;
	}

	/** Marks the theme in use. */
	public void refresh()
	{
		boolean main = target.getSelectedIndex() <= 0;
		Theme current = configManager.getConfiguration(BarwrightConfig.GROUP, themeKey(), Theme.class);
		if (current == null)
		{
			current = main ? config.theme() : Theme.SAME_AS_MAIN;
		}
		if (main && current == Theme.SAME_AS_MAIN)
		{
			// The main theme cannot follow itself and falls back to the default look
			current = Theme.CLEAN_FLAT;
		}
		for (ThemeCard card : cards)
		{
			card.setPicked(card.getTheme() == current);
			card.setVisible(!main || card.getTheme() != Theme.SAME_AS_MAIN);
		}
		revalidate();
		repaint();
	}

	private String themeKey()
	{
		int index = target.getSelectedIndex();
		return index <= 0 ? "theme" : BarType.values()[index - 1].getKeyPrefix() + "Theme";
	}

	private void pick(Theme theme)
	{
		configManager.setConfiguration(BarwrightConfig.GROUP, themeKey(), theme);
		refresh();
	}

	private void copy()
	{
		try
		{
			Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(setups.copy()), null);
			say("Setup copied to the clipboard.", false);
		}
		catch (IllegalStateException e)
		{
			say("The clipboard is busy. Try again.", true);
		}
	}

	private void paste()
	{
		String text;
		try
		{
			text = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
		}
		catch (UnsupportedFlavorException | IOException e)
		{
			say("The clipboard does not hold a Better Status Bars setup.", true);
			return;
		}
		catch (IllegalStateException e)
		{
			say("The clipboard is busy. Try again.", true);
			return;
		}
		if (!confirm("Replace all your Better Status Bars settings with the copied setup?"))
		{
			return;
		}
		try
		{
			setups.paste(text);
			say("Setup applied.", false);
		}
		catch (SetupCodec.InvalidSetupException e)
		{
			say(e.getMessage(), true);
		}
		refresh();
	}

	private void resetAll()
	{
		if (confirm("Set every Better Status Bars setting back to default? This cannot be undone."))
		{
			setups.resetAll();
			placement.resetPositions();
			say("All settings are back to default.", false);
			refresh();
		}
	}

	private boolean confirm(String question)
	{
		return JOptionPane.showConfirmDialog(SwingUtilities.getWindowAncestor(this), question, "Better Status Bars",
			JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION;
	}

	private void say(String text, boolean error)
	{
		message.setText("<html>" + text.replace("<", "&lt;") + "</html>");
		message.setForeground(error ? ERROR : ColorScheme.LIGHT_GRAY_COLOR);
	}
}
