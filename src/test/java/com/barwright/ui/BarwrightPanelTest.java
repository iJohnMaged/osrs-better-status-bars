package com.barwright.ui;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.barwright.BarwrightConfig;
import com.barwright.theme.Theme;
import com.barwright.vitals.BarType;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import javax.swing.border.CompoundBorder;
import javax.swing.border.LineBorder;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.ColorScheme;
import org.junit.Test;

public class BarwrightPanelTest
{
	private final ConfigManager configManager = mock(ConfigManager.class);

	@Test
	public void clickingAThemeSetsItForTheChosenTarget() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			BarwrightPanel panel = new BarwrightPanel(Fixtures.config(), configManager, null, null);
			Theme last = Theme.values()[Theme.values().length - 1];

			List<ThemeCard> cards = find(panel, ThemeCard.class);
			assertEquals("following the main theme makes no sense for the main theme",
				Theme.values().length - 1, cards.stream().filter(Component::isVisible).count());
			click(cards.get(last.ordinal()));
			verify(configManager).setConfiguration(BarwrightConfig.GROUP, "theme", (Object) last);

			find(panel, JComboBox.class).get(0).setSelectedIndex(2);
			assertEquals(Theme.values().length, cards.stream().filter(Component::isVisible).count());
			click(cards.get(0));
			verify(configManager).setConfiguration(BarwrightConfig.GROUP, "prayerTheme", (Object) Theme.SAME_AS_MAIN);
		});
	}

	@Test
	public void mainThemeFollowingItselfMarksTheDefault() throws Exception
	{
		when(configManager.getConfiguration(BarwrightConfig.GROUP, "theme", (Type) Theme.class)).thenReturn(Theme.SAME_AS_MAIN);
		SwingUtilities.invokeAndWait(() ->
		{
			List<ThemeCard> cards = find(new BarwrightPanel(Fixtures.config(), configManager, null, null), ThemeCard.class);
			assertEquals(borderColor(cards.get(Theme.CLEAN_FLAT.ordinal())), ColorScheme.BRAND_ORANGE);
			assertEquals(1, cards.stream().filter(c -> borderColor(c).equals(ColorScheme.BRAND_ORANGE)).count());
		});
		assertEquals("and it looks like it too", Theme.CLEAN_FLAT.style(BarType.PRAYER), Theme.SAME_AS_MAIN.style(BarType.PRAYER));
	}

	private static Color borderColor(ThemeCard card)
	{
		return ((LineBorder) ((CompoundBorder) card.getBorder()).getOutsideBorder()).getLineColor();
	}

	private static void click(Component c)
	{
		c.dispatchEvent(new MouseEvent(c, MouseEvent.MOUSE_PRESSED, 0, 0, 1, 1, 1, false));
	}

	private static <T> List<T> find(Container root, Class<T> type)
	{
		List<T> found = new ArrayList<>();
		for (Component c : root.getComponents())
		{
			if (type.isInstance(c))
			{
				found.add(type.cast(c));
			}
			else if (c instanceof Container)
			{
				found.addAll(find((Container) c, type));
			}
		}
		return found;
	}
}
