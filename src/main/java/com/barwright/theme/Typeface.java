package com.barwright.theme;

import java.awt.Font;
import net.runelite.client.ui.FontManager;

/** Fonts the themes use. */
enum Typeface
{
	SMALL
	{
		@Override
		Font font()
		{
			return null;
		}
	},
	REGULAR
	{
		@Override
		Font font()
		{
			return FontManager.getRunescapeFont();
		}
	},
	BOLD
	{
		@Override
		Font font()
		{
			return FontManager.getRunescapeBoldFont();
		}
	},
	MONO
	{
		private final Font font = new Font(Font.MONOSPACED, Font.BOLD, 12);

		@Override
		Font font()
		{
			return font;
		}
	},
	SERIF
	{
		private final Font font = new Font(Font.SERIF, Font.BOLD, 13);

		@Override
		Font font()
		{
			return font;
		}
	};

	/** Null: the RuneScape small font. */
	abstract Font font();
}
