package com.barwright.ui;

import static com.barwright.ui.Fixtures.appearance;
import static com.barwright.ui.Fixtures.config;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.when;
import com.barwright.BarwrightConfig;
import com.barwright.options.BarDirection;
import com.barwright.options.IconPosition;
import com.barwright.options.TextPosition;
import com.barwright.options.TimePosition;
import com.barwright.vitals.BarType;
import java.awt.Dimension;
import java.awt.Rectangle;
import org.junit.Test;

public class BarLayoutTest
{
	private final BarwrightConfig config = config();

	private BarLayout layout()
	{
		return appearance(config).bar(BarType.PRAYER).layout;
	}

	@Test
	public void bareBarFillsTheOverlay()
	{
		when(config.prayerIcon()).thenReturn(IconPosition.NONE);
		when(config.timePosition()).thenReturn(TimePosition.CENTRE);
		BarLayout layout = layout();
		assertEquals(new Dimension(180, 20), layout.size);
		assertEquals(new Rectangle(0, 0, 180, 20), layout.bar);
		assertNull(layout.icon);
		assertNull(layout.number);
		assertNull(layout.time);
	}

	@Test
	public void partsNeverOverlapInAnyCombination()
	{
		for (BarDirection direction : BarDirection.values())
		{
			for (TextPosition text : TextPosition.values())
			{
				for (TimePosition time : TimePosition.values())
				{
					for (IconPosition icon : IconPosition.values())
					{
						when(config.prayerDirection()).thenReturn(direction);
						when(config.prayerTextPosition()).thenReturn(text);
						when(config.timePosition()).thenReturn(time);
						when(config.prayerIcon()).thenReturn(icon);
						BarLayout layout = layout();
						String name = direction + " " + text + " " + time + " " + icon;
						Rectangle all = new Rectangle(layout.size);
						Rectangle[] parts = {layout.bar, layout.icon, layout.number, layout.time};
						for (int i = 0; i < parts.length; i++)
						{
							if (parts[i] == null)
							{
								continue;
							}
							assertTrue(name, all.contains(parts[i]));
							for (int j = i + 1; j < parts.length; j++)
							{
								assertFalse(name, parts[j] != null && parts[i].intersects(parts[j]));
							}
						}
						assertEquals(name, direction.isHorizontal() ? 180 : 20, layout.bar.width);
						assertEquals(name, direction.isHorizontal() ? 20 : 180, layout.bar.height);
					}
				}
			}
		}
	}

	@Test
	public void draggedSizeChangesOnlyTheBarNotItsExtras()
	{
		BarLayout layout = layout();
		Dimension target = new Dimension(layout.size.width + 30, layout.size.height + 5);
		assertEquals(new Dimension(210, 25), layout.resized(target, appearance(config).bar(BarType.PRAYER).settings));

		when(config.prayerDirection()).thenReturn(BarDirection.UP);
		layout = layout();
		target = new Dimension(layout.size.width + 5, layout.size.height + 30);
		assertEquals("length is the long side", new Dimension(210, 25),
			layout.resized(target, appearance(config).bar(BarType.PRAYER).settings));
	}

	@Test
	public void draggedSizeStaysWithinTheSettingsRange()
	{
		BarLayout layout = layout();
		assertEquals(new Dimension(20, 3), layout.resized(new Dimension(1, 1), appearance(config).bar(BarType.PRAYER).settings));
		assertEquals(new Dimension(1500, 300), layout.resized(new Dimension(9000, 9000), appearance(config).bar(BarType.PRAYER).settings));
	}
}
