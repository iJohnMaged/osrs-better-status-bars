package com.barwright.ui;

import static com.barwright.ui.Fixtures.STYLE;
import static com.barwright.ui.Fixtures.config;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertSame;
import static org.mockito.Mockito.when;
import com.barwright.BarSettings;
import com.barwright.BarwrightConfig;
import com.barwright.theme.BarStyle;
import com.barwright.vitals.BarType;
import com.barwright.vitals.Condition;
import java.awt.Color;
import java.util.Map;
import org.junit.Test;

public class StyleResolverTest
{
	private final BarwrightConfig config = config();

	private Map<Condition, BarStyle> resolve()
	{
		return StyleResolver.resolve(STYLE, config, BarSettings.of(config, BarType.HITPOINTS));
	}

	@Test
	public void defaultsKeepTheThemesLook()
	{
		assertEquals(STYLE, resolve().get(Condition.NONE));
	}

	@Test
	public void ownColourMovesTheAccentAlong()
	{
		when(config.hpCustomColor()).thenReturn(true);
		when(config.hpColor()).thenReturn(new Color(40, 40, 200));
		BarStyle style = resolve().get(Condition.NONE);
		assertEquals(new Color(40, 40, 200), style.getColor());
		assertEquals("accent keeps the blue hue", style.getAccent().getBlue(),
			Math.max(style.getAccent().getRed(), style.getAccent().getBlue()));
		assertNotEquals(STYLE.getAccent(), style.getAccent());
	}

	@Test
	public void conditionsRecolourUnlessSwitchedOff()
	{
		assertNotEquals(STYLE.getColor(), resolve().get(Condition.POISON).getColor());
		assertNotEquals(resolve().get(Condition.POISON).getColor(), resolve().get(Condition.VENOM).getColor());

		when(config.hpConditions()).thenReturn(false);
		Map<Condition, BarStyle> styles = resolve();
		assertSame(styles.get(Condition.NONE), styles.get(Condition.POISON));
		assertNotEquals("stamina has its own switch", STYLE.getColor(), styles.get(Condition.STAMINA).getColor());
	}

	@Test
	public void sharedOverridesApply()
	{
		when(config.backgroundOpacity()).thenReturn(50);
		when(config.animations()).thenReturn(false);
		when(config.customTextColor()).thenReturn(true);
		when(config.textColor()).thenReturn(Color.PINK);
		when(config.customFont()).thenReturn(true);
		BarStyle style = resolve().get(Condition.NONE);
		assertEquals(100, style.getBackground().getAlpha());
		assertFalse(style.isAnimated());
		assertEquals(Color.PINK, style.getTextColor());
		assertEquals(config.font().getFont(), style.getFont());
	}
}
