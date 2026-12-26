package com.barwright;

import com.barwright.options.Arrangement;
import com.barwright.options.BarDirection;
import com.barwright.options.IconPosition;
import com.barwright.options.ShowWhen;
import com.barwright.options.TextMode;
import com.barwright.options.TextPosition;
import com.barwright.options.TimeFormat;
import com.barwright.options.TimePosition;
import com.barwright.theme.CornerShape;
import com.barwright.theme.FillStyle;
import com.barwright.theme.FrameStyle;
import com.barwright.theme.Theme;
import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.FontType;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(BarwrightConfig.GROUP)
public interface BarwrightConfig extends Config
{
	String GROUP = "barwright";

	@ConfigItem(
		keyName = "combatOnly",
		name = "Only show in combat",
		description = "Hide the bars unless you are fighting. Each bar's own 'Show when' still applies. Hold Alt to see them all.",
		position = -2
	)
	default boolean combatOnly()
	{
		return false;
	}

	@Range(min = 1, max = 300)
	@Units(Units.SECONDS)
	@ConfigItem(
		keyName = "combatTimeout",
		name = "Hide after combat",
		description = "How long the bars stay after the last hit you deal or take. Below about 5 seconds they can blink between slow attacks.",
		position = -1
	)
	default int combatTimeout()
	{
		return 10;
	}

	@ConfigSection(
		name = "Look",
		description = "Theme, font and colours shared by every bar.",
		position = 1
	)
	String lookSection = "look";

	@ConfigItem(
		keyName = "theme",
		name = "Theme",
		description = "The look of every bar. Bars can pick their own theme in their section. The Barwright side panel shows them all. 'Same as main theme' means Clean Flat here.",
		position = 1,
		section = lookSection
	)
	default Theme theme()
	{
		return Theme.CLEAN_FLAT;
	}

	@ConfigItem(
		keyName = "fill",
		name = "Fill",
		description = "Paint the filled part differently from the theme.",
		position = 2,
		section = lookSection
	)
	default FillStyle fill()
	{
		return FillStyle.THEME;
	}

	@ConfigItem(
		keyName = "frame",
		name = "Frame",
		description = "Use a different frame than the theme's.",
		position = 3,
		section = lookSection
	)
	default FrameStyle frame()
	{
		return FrameStyle.THEME;
	}

	@ConfigItem(
		keyName = "shape",
		name = "Shape",
		description = "Use a different outline than the theme's.",
		position = 4,
		section = lookSection
	)
	default CornerShape shape()
	{
		return CornerShape.THEME;
	}

	@Range(min = 10, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "opacity",
		name = "Opacity",
		description = "How solid the bars are.",
		position = 5,
		section = lookSection
	)
	default int opacity()
	{
		return 100;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "backgroundOpacity",
		name = "Background opacity",
		description = "How solid the empty part of a bar is, as a share of the theme's own.",
		position = 6,
		section = lookSection
	)
	default int backgroundOpacity()
	{
		return 100;
	}

	@ConfigItem(
		keyName = "smoothing",
		name = "Smooth changes",
		description = "Slide to a new value instead of jumping.",
		position = 7,
		section = lookSection
	)
	default boolean smoothing()
	{
		return true;
	}

	@ConfigItem(
		keyName = "animations",
		name = "Theme animations",
		description = "Let themes move: waves, embers, flicker. Off also stops the preview and warning pulse.",
		position = 8,
		section = lookSection
	)
	default boolean animations()
	{
		return true;
	}

	@ConfigItem(
		keyName = "customFont",
		name = "Use own font",
		description = "Use the font below instead of the theme's.",
		position = 9,
		section = lookSection
	)
	default boolean customFont()
	{
		return false;
	}

	@ConfigItem(
		keyName = "font",
		name = "Font",
		description = "Font for all numbers when 'Use own font' is on.",
		position = 10,
		section = lookSection
	)
	default FontType font()
	{
		return FontType.SMALL;
	}

	@ConfigItem(
		keyName = "customTextColor",
		name = "Use own text colour",
		description = "Use the text colour below instead of the theme's.",
		position = 11,
		section = lookSection
	)
	default boolean customTextColor()
	{
		return false;
	}

	@Alpha
	@ConfigItem(
		keyName = "textColor",
		name = "Text colour",
		description = "Text colour when 'Use own text colour' is on.",
		position = 12,
		section = lookSection
	)
	default Color textColor()
	{
		return Color.WHITE;
	}

	@ConfigSection(
		name = "Layout and visibility",
		description = "Where bars sit and when they hide. Hold Alt and drag to move a bar; Alt and right-click puts it back.",
		position = 2,
		closedByDefault = true
	)
	String layoutSection = "layout";

	@ConfigItem(
		keyName = "arrangement",
		name = "Starting layout",
		description = "Where bars go until you drag them.",
		position = 13,
		section = layoutSection
	)
	default Arrangement arrangement()
	{
		return Arrangement.STACKED;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "spacing",
		name = "Spacing",
		description = "Gap between bars in the starting layout.",
		position = 14,
		section = layoutSection
	)
	default int spacing()
	{
		return 6;
	}

	@ConfigItem(
		keyName = "hideWhileBanking",
		name = "Hide while banking",
		description = "Hide the bars while the bank is open. Turn off to preview food and potions in the bank.",
		position = 15,
		section = layoutSection
	)
	default boolean hideWhileBanking()
	{
		return true;
	}

	@Range(min = 0, max = 60)
	@Units(Units.SECONDS)
	@ConfigItem(
		keyName = "hideDelay",
		name = "Hide delay",
		description = "Keep a bar up this long after it no longer needs to show.",
		position = 16,
		section = layoutSection
	)
	default int hideDelay()
	{
		return 3;
	}

	@ConfigSection(
		name = "Low warning",
		description = "A glow over bars that run low. Each bar has its own threshold.",
		position = 3,
		closedByDefault = true
	)
	String warningSection = "warning";

	@ConfigItem(
		keyName = "warningEnabled",
		name = "Warn when low",
		description = "Glow when a bar drops to its low threshold.",
		position = 17,
		section = warningSection
	)
	default boolean warningEnabled()
	{
		return true;
	}

	@ConfigItem(
		keyName = "warningPulse",
		name = "Pulse",
		description = "Pulse the glow instead of keeping it steady.",
		position = 18,
		section = warningSection
	)
	default boolean warningPulse()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		keyName = "warningColor",
		name = "Warning colour",
		description = "Colour of the glow.",
		position = 19,
		section = warningSection
	)
	default Color warningColor()
	{
		return new Color(255, 40, 40, 170);
	}

	@ConfigSection(
		name = "Food and potion preview",
		description = "Shows on the bars what the item under your mouse would do.",
		position = 4,
		closedByDefault = true
	)
	String previewSection = "preview";

	@ConfigItem(
		keyName = "previewEnabled",
		name = "Show preview",
		description = "Hover food or a potion to see each bar after using it.",
		position = 20,
		section = previewSection
	)
	default boolean previewEnabled()
	{
		return true;
	}

	@ConfigItem(
		keyName = "previewPulse",
		name = "Pulse",
		description = "Gently pulse the preview.",
		position = 21,
		section = previewSection
	)
	default boolean previewPulse()
	{
		return true;
	}

	@ConfigItem(
		keyName = "previewText",
		name = "Show amount",
		description = "Add the change to the number, such as 45 +20.",
		position = 22,
		section = previewSection
	)
	default boolean previewText()
	{
		return true;
	}

	@ConfigItem(
		keyName = "previewTime",
		name = "Preview prayer time",
		description = "Show the prayer time you would have after the potion.",
		position = 23,
		section = previewSection
	)
	default boolean previewTime()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		keyName = "gainColor",
		name = "Gain colour",
		description = "Colour of what you would gain.",
		position = 24,
		section = previewSection
	)
	default Color gainColor()
	{
		return new Color(255, 255, 255, 130);
	}

	@Alpha
	@ConfigItem(
		keyName = "lossColor",
		name = "Loss colour",
		description = "Colour of what you would lose.",
		position = 25,
		section = previewSection
	)
	default Color lossColor()
	{
		return new Color(255, 70, 40, 170);
	}

	@ConfigSection(
		name = "Hitpoints",
		description = "The hitpoints bar.",
		position = 10,
		closedByDefault = true
	)
	String hpSection = "hp";

	@ConfigItem(
		keyName = "hpShow",
		name = "Show",
		description = "Show this bar.",
		position = 28,
		section = hpSection
	)
	default boolean hpShow()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hpTheme",
		name = "Theme",
		description = "A theme for this bar only.",
		position = 29,
		section = hpSection
	)
	default Theme hpTheme()
	{
		return Theme.SAME_AS_MAIN;
	}

	@ConfigItem(
		keyName = "hpDirection",
		name = "Orientation",
		description = "Horizontal or vertical, and which way it fills.",
		position = 30,
		section = hpSection
	)
	default BarDirection hpDirection()
	{
		return BarDirection.RIGHT;
	}

	@Range(min = 20, max = 1500)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "hpLength",
		name = "Length",
		description = "Long side. You can also hold Alt and drag an edge of the bar.",
		position = 31,
		section = hpSection
	)
	default int hpLength()
	{
		return 180;
	}

	@Range(min = 3, max = 300)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "hpThickness",
		name = "Thickness",
		description = "Short side. Alt and dragging an edge does not work on very thin bars.",
		position = 32,
		section = hpSection
	)
	default int hpThickness()
	{
		return 20;
	}

	@ConfigItem(
		keyName = "hpShowWhen",
		name = "Visible",
		description = "When to show it. In use means recently hurt.",
		position = 33,
		section = hpSection
	)
	default ShowWhen hpShowWhen()
	{
		return ShowWhen.ALWAYS;
	}

	@ConfigItem(
		keyName = "hpText",
		name = "Number",
		description = "What number to show.",
		position = 34,
		section = hpSection
	)
	default TextMode hpText()
	{
		return TextMode.CURRENT_AND_MAX;
	}

	@ConfigItem(
		keyName = "hpTextPosition",
		name = "Number position",
		description = "Where the number goes.",
		position = 35,
		section = hpSection
	)
	default TextPosition hpTextPosition()
	{
		return TextPosition.CENTRE;
	}

	@ConfigItem(
		keyName = "hpIcon",
		name = "Icon",
		description = "Show the game's icon beside the number or outside the bar. With no number, it takes the number's place.",
		position = 36,
		section = hpSection
	)
	default IconPosition hpIcon()
	{
		return IconPosition.WITH_NUMBER;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "hpLowThreshold",
		name = "Low threshold",
		description = "Warn at or below this share of the full bar. 0 turns it off.",
		position = 37,
		section = hpSection
	)
	default int hpLowThreshold()
	{
		return 25;
	}

	@ConfigItem(
		keyName = "hpCustomColor",
		name = "Use own colour",
		description = "Use the colour below instead of the theme's.",
		position = 38,
		section = hpSection
	)
	default boolean hpCustomColor()
	{
		return false;
	}

	@Alpha
	@ConfigItem(
		keyName = "hpColor",
		name = "Colour",
		description = "Bar colour when 'Use own colour' is on.",
		position = 39,
		section = hpSection
	)
	default Color hpColor()
	{
		return new Color(200, 40, 40);
	}

	@ConfigItem(
		keyName = "hpConditions",
		name = "Poison and venom colours",
		description = "Change colour while poisoned, envenomed or diseased.",
		position = 40,
		section = hpSection
	)
	default boolean hpConditions()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hpRegen",
		name = "Regeneration line",
		description = "Show progress to the next natural heal.",
		position = 41,
		section = hpSection
	)
	default boolean hpRegen()
	{
		return false;
	}

	@ConfigSection(
		name = "Prayer",
		description = "The prayer bar.",
		position = 11,
		closedByDefault = true
	)
	String prayerSection = "prayer";

	@ConfigItem(
		keyName = "prayerShow",
		name = "Show",
		description = "Show this bar.",
		position = 42,
		section = prayerSection
	)
	default boolean prayerShow()
	{
		return true;
	}

	@ConfigItem(
		keyName = "prayerTheme",
		name = "Theme",
		description = "A theme for this bar only.",
		position = 43,
		section = prayerSection
	)
	default Theme prayerTheme()
	{
		return Theme.SAME_AS_MAIN;
	}

	@ConfigItem(
		keyName = "prayerDirection",
		name = "Orientation",
		description = "Horizontal or vertical, and which way it fills.",
		position = 44,
		section = prayerSection
	)
	default BarDirection prayerDirection()
	{
		return BarDirection.RIGHT;
	}

	@Range(min = 20, max = 1500)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "prayerLength",
		name = "Length",
		description = "Long side. You can also hold Alt and drag an edge of the bar.",
		position = 45,
		section = prayerSection
	)
	default int prayerLength()
	{
		return 180;
	}

	@Range(min = 3, max = 300)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "prayerThickness",
		name = "Thickness",
		description = "Short side. Alt and dragging an edge does not work on very thin bars.",
		position = 46,
		section = prayerSection
	)
	default int prayerThickness()
	{
		return 20;
	}

	@ConfigItem(
		keyName = "prayerShowWhen",
		name = "Visible",
		description = "When to show it. In use means a prayer is on.",
		position = 47,
		section = prayerSection
	)
	default ShowWhen prayerShowWhen()
	{
		return ShowWhen.ALWAYS;
	}

	@ConfigItem(
		keyName = "prayerText",
		name = "Number",
		description = "What number to show.",
		position = 48,
		section = prayerSection
	)
	default TextMode prayerText()
	{
		return TextMode.CURRENT_AND_MAX;
	}

	@ConfigItem(
		keyName = "prayerTextPosition",
		name = "Number position",
		description = "Where the number goes.",
		position = 49,
		section = prayerSection
	)
	default TextPosition prayerTextPosition()
	{
		return TextPosition.CENTRE;
	}

	@ConfigItem(
		keyName = "prayerIcon",
		name = "Icon",
		description = "Show the game's icon beside the number or outside the bar. With no number, it takes the number's place.",
		position = 50,
		section = prayerSection
	)
	default IconPosition prayerIcon()
	{
		return IconPosition.WITH_NUMBER;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "prayerLowThreshold",
		name = "Low threshold",
		description = "Warn at or below this share of the full bar. 0 turns it off.",
		position = 51,
		section = prayerSection
	)
	default int prayerLowThreshold()
	{
		return 20;
	}

	@ConfigItem(
		keyName = "prayerCustomColor",
		name = "Use own colour",
		description = "Use the colour below instead of the theme's.",
		position = 52,
		section = prayerSection
	)
	default boolean prayerCustomColor()
	{
		return false;
	}

	@Alpha
	@ConfigItem(
		keyName = "prayerColor",
		name = "Colour",
		description = "Bar colour when 'Use own colour' is on.",
		position = 53,
		section = prayerSection
	)
	default Color prayerColor()
	{
		return new Color(50, 190, 190);
	}

	@ConfigItem(
		keyName = "timeShow",
		name = "Show time left",
		description = "Show how long your prayer lasts with the prayers and gear you are using.",
		position = 54,
		section = prayerSection
	)
	default boolean timeShow()
	{
		return true;
	}

	@ConfigItem(
		keyName = "timePosition",
		name = "Time position",
		description = "Where the time goes.",
		position = 55,
		section = prayerSection
	)
	default TimePosition timePosition()
	{
		return TimePosition.AFTER;
	}

	@ConfigItem(
		keyName = "timeFormat",
		name = "Time format",
		description = "How the time is written.",
		position = 56,
		section = prayerSection
	)
	default TimeFormat timeFormat()
	{
		return TimeFormat.CLOCK;
	}

	@ConfigItem(
		keyName = "timeApprox",
		name = "Mark estimates",
		description = "Put ~ before the time until the first point drains. The game hides how far into a point you are, so the time can be off by up to one point until then.",
		position = 57,
		section = prayerSection
	)
	default boolean timeApprox()
	{
		return true;
	}

	@Range(min = 0, max = 600)
	@Units(Units.SECONDS)
	@ConfigItem(
		keyName = "timeWarning",
		name = "Time warning",
		description = "Also warn when this little time is left. 0 turns it off.",
		position = 58,
		section = prayerSection
	)
	default int timeWarning()
	{
		return 15;
	}

	@ConfigSection(
		name = "Run energy",
		description = "The run energy bar.",
		position = 12,
		closedByDefault = true
	)
	String runSection = "run";

	@ConfigItem(
		keyName = "runShow",
		name = "Show",
		description = "Show this bar.",
		position = 59,
		section = runSection
	)
	default boolean runShow()
	{
		return true;
	}

	@ConfigItem(
		keyName = "runTheme",
		name = "Theme",
		description = "A theme for this bar only.",
		position = 60,
		section = runSection
	)
	default Theme runTheme()
	{
		return Theme.SAME_AS_MAIN;
	}

	@ConfigItem(
		keyName = "runDirection",
		name = "Orientation",
		description = "Horizontal or vertical, and which way it fills.",
		position = 61,
		section = runSection
	)
	default BarDirection runDirection()
	{
		return BarDirection.RIGHT;
	}

	@Range(min = 20, max = 1500)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "runLength",
		name = "Length",
		description = "Long side. You can also hold Alt and drag an edge of the bar.",
		position = 62,
		section = runSection
	)
	default int runLength()
	{
		return 180;
	}

	@Range(min = 3, max = 300)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "runThickness",
		name = "Thickness",
		description = "Short side. Alt and dragging an edge does not work on very thin bars.",
		position = 63,
		section = runSection
	)
	default int runThickness()
	{
		return 20;
	}

	@ConfigItem(
		keyName = "runShowWhen",
		name = "Visible",
		description = "When to show it. In use means run is on.",
		position = 64,
		section = runSection
	)
	default ShowWhen runShowWhen()
	{
		return ShowWhen.ALWAYS;
	}

	@ConfigItem(
		keyName = "runText",
		name = "Number",
		description = "What number to show.",
		position = 65,
		section = runSection
	)
	default TextMode runText()
	{
		return TextMode.PERCENT;
	}

	@ConfigItem(
		keyName = "runTextPosition",
		name = "Number position",
		description = "Where the number goes.",
		position = 66,
		section = runSection
	)
	default TextPosition runTextPosition()
	{
		return TextPosition.CENTRE;
	}

	@ConfigItem(
		keyName = "runIcon",
		name = "Icon",
		description = "Show the game's icon beside the number or outside the bar. With no number, it takes the number's place.",
		position = 67,
		section = runSection
	)
	default IconPosition runIcon()
	{
		return IconPosition.WITH_NUMBER;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "runLowThreshold",
		name = "Low threshold",
		description = "Warn at or below this share of the full bar. 0 turns it off.",
		position = 68,
		section = runSection
	)
	default int runLowThreshold()
	{
		return 10;
	}

	@ConfigItem(
		keyName = "runCustomColor",
		name = "Use own colour",
		description = "Use the colour below instead of the theme's.",
		position = 69,
		section = runSection
	)
	default boolean runCustomColor()
	{
		return false;
	}

	@Alpha
	@ConfigItem(
		keyName = "runColor",
		name = "Colour",
		description = "Bar colour when 'Use own colour' is on.",
		position = 70,
		section = runSection
	)
	default Color runColor()
	{
		return new Color(215, 170, 50);
	}

	@ConfigItem(
		keyName = "runStamina",
		name = "Stamina colour",
		description = "Change colour while a stamina potion is active.",
		position = 71,
		section = runSection
	)
	default boolean runStamina()
	{
		return true;
	}

	@ConfigSection(
		name = "Special attack",
		description = "The special attack bar.",
		position = 13,
		closedByDefault = true
	)
	String specSection = "spec";

	@ConfigItem(
		keyName = "specShow",
		name = "Show",
		description = "Show this bar.",
		position = 72,
		section = specSection
	)
	default boolean specShow()
	{
		return true;
	}

	@ConfigItem(
		keyName = "specTheme",
		name = "Theme",
		description = "A theme for this bar only.",
		position = 73,
		section = specSection
	)
	default Theme specTheme()
	{
		return Theme.SAME_AS_MAIN;
	}

	@ConfigItem(
		keyName = "specDirection",
		name = "Orientation",
		description = "Horizontal or vertical, and which way it fills.",
		position = 74,
		section = specSection
	)
	default BarDirection specDirection()
	{
		return BarDirection.RIGHT;
	}

	@Range(min = 20, max = 1500)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "specLength",
		name = "Length",
		description = "Long side. You can also hold Alt and drag an edge of the bar.",
		position = 75,
		section = specSection
	)
	default int specLength()
	{
		return 180;
	}

	@Range(min = 3, max = 300)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "specThickness",
		name = "Thickness",
		description = "Short side. Alt and dragging an edge does not work on very thin bars.",
		position = 76,
		section = specSection
	)
	default int specThickness()
	{
		return 20;
	}

	@ConfigItem(
		keyName = "specShowWhen",
		name = "Visible",
		description = "When to show it. In use means the special attack is armed.",
		position = 77,
		section = specSection
	)
	default ShowWhen specShowWhen()
	{
		return ShowWhen.ALWAYS;
	}

	@ConfigItem(
		keyName = "specText",
		name = "Number",
		description = "What number to show.",
		position = 78,
		section = specSection
	)
	default TextMode specText()
	{
		return TextMode.PERCENT;
	}

	@ConfigItem(
		keyName = "specTextPosition",
		name = "Number position",
		description = "Where the number goes.",
		position = 79,
		section = specSection
	)
	default TextPosition specTextPosition()
	{
		return TextPosition.CENTRE;
	}

	@ConfigItem(
		keyName = "specIcon",
		name = "Icon",
		description = "Show the game's icon beside the number or outside the bar. With no number, it takes the number's place.",
		position = 80,
		section = specSection
	)
	default IconPosition specIcon()
	{
		return IconPosition.WITH_NUMBER;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "specLowThreshold",
		name = "Low threshold",
		description = "Warn at or below this share of the full bar. 0 turns it off.",
		position = 81,
		section = specSection
	)
	default int specLowThreshold()
	{
		return 0;
	}

	@ConfigItem(
		keyName = "specCustomColor",
		name = "Use own colour",
		description = "Use the colour below instead of the theme's.",
		position = 82,
		section = specSection
	)
	default boolean specCustomColor()
	{
		return false;
	}

	@Alpha
	@ConfigItem(
		keyName = "specColor",
		name = "Colour",
		description = "Bar colour when 'Use own colour' is on.",
		position = 83,
		section = specSection
	)
	default Color specColor()
	{
		return new Color(70, 170, 70);
	}

	@ConfigItem(
		keyName = "specRegen",
		name = "Regeneration line",
		description = "Show progress to the next 10%.",
		position = 84,
		section = specSection
	)
	default boolean specRegen()
	{
		return true;
	}

	@ConfigSection(
		name = "Prayers above head",
		description = "Your own active prayers above your character. Only you see it.",
		position = 20,
		closedByDefault = true
	)
	String overheadSection = "overhead";

	@ConfigItem(
		keyName = "overheadShow",
		name = "Show active prayers",
		description = "Draw icons of your active prayers above your character.",
		position = 85,
		section = overheadSection
	)
	default boolean overheadShow()
	{
		return false;
	}

	@ConfigItem(
		keyName = "overheadHideNative",
		name = "Skip overhead prayers",
		description = "Leave out prayers the game already shows above you, such as Protect from Melee.",
		position = 86,
		section = overheadSection
	)
	default boolean overheadHideNative()
	{
		return true;
	}

	@Range(min = 8, max = 64)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "overheadSize",
		name = "Icon size",
		description = "Size of each icon.",
		position = 87,
		section = overheadSection
	)
	default int overheadSize()
	{
		return 24;
	}

	@Range(min = 1, max = 29)
	@ConfigItem(
		keyName = "overheadPerRow",
		name = "Icons per row",
		description = "Start a new row after this many.",
		position = 88,
		section = overheadSection
	)
	default int overheadPerRow()
	{
		return 4;
	}

	@Range(min = 0, max = 30)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "overheadSpacing",
		name = "Spacing",
		description = "Gap between icons.",
		position = 89,
		section = overheadSection
	)
	default int overheadSpacing()
	{
		return 2;
	}

	@Range(min = -300, max = 300)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "overheadOffsetX",
		name = "Move sideways",
		description = "Negative is left, positive is right.",
		position = 90,
		section = overheadSection
	)
	default int overheadOffsetX()
	{
		return 0;
	}

	@Range(min = -300, max = 300)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "overheadOffsetY",
		name = "Move up",
		description = "Positive is up, negative is down.",
		position = 91,
		section = overheadSection
	)
	default int overheadOffsetY()
	{
		return 0;
	}

	@Range(min = 10, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "overheadOpacity",
		name = "Opacity",
		description = "How solid the icons are.",
		position = 92,
		section = overheadSection
	)
	default int overheadOpacity()
	{
		return 100;
	}

	@ConfigItem(
		keyName = "overheadBackground",
		name = "Background",
		description = "Put a dark plate behind the icons.",
		position = 93,
		section = overheadSection
	)
	default boolean overheadBackground()
	{
		return false;
	}

	@ConfigItem(
		keyName = "overheadTime",
		name = "Show time left",
		description = "Write the prayer time left under the icons.",
		position = 94,
		section = overheadSection
	)
	default boolean overheadTime()
	{
		return false;
	}
}
