package com.barwright.theme;

import com.barwright.vitals.BarType;
import java.awt.Color;

/** The built-in looks. */
public enum Theme
{
	/** Only meaningful for a single bar: follow the main theme. */
	SAME_AS_MAIN("Same as main theme"),
	CLEAN_FLAT("Clean Flat", FillStyle.FLAT, FrameStyle.NONE, CornerShape.SQUARE, Typeface.SMALL,
		new int[]{0xC01B1D22, 0xFF000000, 0xFF000000, 0xFFFFFFFF, 0xFF101010},
		new int[]{0xFFD64545, 0xFFD64545, 0xFF3FA7D6, 0xFF3FA7D6,
			0xFFE3B23C, 0xFFE3B23C, 0xFF59B26A, 0xFF59B26A}),
	HAIRLINE("Hairline", FillStyle.RULE, FrameStyle.NONE, CornerShape.SQUARE, Typeface.SMALL,
		new int[]{0x90303238, 0xFF000000, 0xFF000000, 0xFFF2F2F2, 0xFF101010},
		new int[]{0xFFFF5C5C, 0xFFFF5C5C, 0xFF5CC8FF, 0xFF5CC8FF,
			0xFFFFD166, 0xFFFFD166, 0xFF7BE08A, 0xFF7BE08A}),
	CAPSULE_GLOSS("Capsule Gloss", FillStyle.GLOSS, FrameStyle.HEAVY, CornerShape.PILL, Typeface.SMALL,
		new int[]{0xE0181A20, 0xFF0C0D11, 0xFF3A3D48, 0xFFFFFFFF, 0xFF151515},
		new int[]{0xFFE8262B, 0xFF8E0B14, 0xFF2F8FF0, 0xFF0F3F9A,
			0xFFF5B01D, 0xFFB06A05, 0xFF4FC52F, 0xFF1E7313}),
	FROSTED_GLASS("Frosted Glass", FillStyle.GRADIENT, FrameStyle.HAIRLINE, CornerShape.ROUNDED, Typeface.SMALL,
		new int[]{0x4AE8F0FF, 0x8CFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF2A3038},
		new int[]{0xC8FF8C94, 0xB0E0566A, 0xC88CC8FF, 0xB0548AE0,
			0xC8FFE08C, 0xB0E0AE50, 0xC8A6F0B4, 0xB058B878}),
	HEART_ROW("Heart Row", FillStyle.HEARTS, FrameStyle.NONE, CornerShape.SQUARE, Typeface.SMALL,
		new int[]{0xA8202026, 0xFF000000, 0xFF000000, 0xFFFFFFFF, 0xFF141414},
		new int[]{0xFFE8283C, 0xFF5A0A14, 0xFF6FC6FF, 0xFF14406E,
			0xFFFFD23E, 0xFF6E4A08, 0xFF8CE04A, 0xFF27520C},
		FillStyle.HEARTS, FillStyle.STARS, FillStyle.FEATHERS, FillStyle.BOLTS),
	BATTERY_CELLS("Battery Cells", FillStyle.SEGMENTS, FrameStyle.BATTERY, CornerShape.ROUNDED, Typeface.SMALL,
		new int[]{0xF0121417, 0xFFC9CED6, 0xFFC9CED6, 0xFFFFFFFF, 0xFF101010},
		new int[]{0xFFFF6257, 0xFFD93A33, 0xFF52C7F5, 0xFF2C97C9,
			0xFFFFC83D, 0xFFDE9B14, 0xFF7BDB57, 0xFF4FAE30}),
	SLANT_RACER("Slant Racer", FillStyle.SLANTED_SEGMENTS, FrameStyle.NONE, CornerShape.SLANTED, Typeface.BOLD,
		new int[]{0xB0202329, 0xFF000000, 0xFF000000, 0xFFFFFFFF, 0xFF0C0C0C},
		new int[]{0xFFFF2E4C, 0xFFFF7A2E, 0xFF1FB6FF, 0xFF7A6BFF,
			0xFFFFE100, 0xFFFF9900, 0xFF2EF27B, 0xFF12C2A9}),
	NEON_TUBE("Neon Tube", FillStyle.NEON, FrameStyle.GLOW, CornerShape.PILL, Typeface.SMALL,
		new int[]{0xF00A0912, 0xFF2A2238, 0xFF7A4BD0, 0xFFFFFFFF, 0xFF120A20},
		new int[]{0xFFFF2E88, 0xFF5A0A38, 0xFF22E6FF, 0xFF06405A,
			0xFFFFE93B, 0xFF5A4A06, 0xFF5BFF5B, 0xFF0A5212}),
	PIXEL_CARTRIDGE("Pixel Cartridge", FillStyle.PIXELS, FrameStyle.PIXEL, CornerShape.STEPPED, Typeface.SMALL,
		new int[]{0xFF2B2A3A, 0xFF0E0D16, 0xFF5A5870, 0xFFFFFFFF, 0xFF0E0D16},
		new int[]{0xFFE43B44, 0xFF9E2835, 0xFF0099DB, 0xFF124E89,
			0xFFFEAE34, 0xFFD77643, 0xFF63C74D, 0xFF3E8948}),
	DITHER_QUEST("Dither Quest", FillStyle.DITHERED, FrameStyle.PIXEL, CornerShape.STEPPED, Typeface.SMALL,
		new int[]{0xFF1C2418, 0xFFD8E0B8, 0xFF5A5870, 0xFFF4FAD8, 0xFF141C10},
		new int[]{0xFFE07878, 0xFF802848, 0xFF78A8D8, 0xFF283878,
			0xFFE8D078, 0xFF985820, 0xFF98D078, 0xFF205848}),
	PHOSPHOR_TERMINAL("Phosphor Terminal", FillStyle.HASHES, FrameStyle.END_BRACKETS, CornerShape.SQUARE, Typeface.MONO,
		new int[]{0xE8040A05, 0xFF35E06A, 0xFF35E06A, 0xFFB8FFCB, 0xFF021004},
		new int[]{0xFFFF7A5C, 0xFFFF7A5C, 0xFF4FD8FF, 0xFF4FD8FF,
			0xFFF5D547, 0xFFF5D547, 0xFF35E06A, 0xFF35E06A}),
	BLUEPRINT("Blueprint", FillStyle.CROSSHATCHED, FrameStyle.DASHED, CornerShape.SQUARE, Typeface.MONO,
		new int[]{0xE8123A78, 0xFFDCEBFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF0B2448},
		new int[]{0xFFFF9C9C, 0xFFFFC4C4, 0xFF9CE4FF, 0xFFD0F4FF,
			0xFFFFE79C, 0xFFFFF3CC, 0xFFB4FFB4, 0xFFDAFFDA}),
	HOLOGRAM("Hologram", FillStyle.SCANLINES, FrameStyle.CORNERS, CornerShape.SQUARE, Typeface.MONO,
		new int[]{0x700A2A38, 0xFF7DF3FF, 0xFF7DF3FF, 0xFFE2FDFF, 0xFF04222E},
		new int[]{0xFFFF6B8E, 0xFFFFC0D0, 0xFF33E1FF, 0xFFB8F7FF,
			0xFFFFD86B, 0xFFFFF0C0, 0xFF6BFFB0, 0xFFC8FFE2}),
	HAZARD_STRIPE("Hazard Stripe", FillStyle.STRIPES, FrameStyle.HEAVY, CornerShape.CHAMFER, Typeface.BOLD,
		new int[]{0xF01A1A1A, 0xFFF2C200, 0xFF000000, 0xFFFFFFFF, 0xFF0A0A0A},
		new int[]{0xFFE0322E, 0xFF5E1210, 0xFF2E9BE0, 0xFF103E62,
			0xFFF2C200, 0xFF4A3C00, 0xFF4DBB3A, 0xFF1C4A14}),
	COMIC_INK("Comic Ink", FillStyle.HALFTONE, FrameStyle.HEAVY, CornerShape.ROUNDED, Typeface.BOLD,
		new int[]{0xFFFFF7E0, 0xFF111111, 0xFF111111, 0xFFFFFFFF, 0xFF111111},
		new int[]{0xFFFF3B30, 0xFFB00020, 0xFF28B5FF, 0xFF0A5FD0,
			0xFFFFD60A, 0xFFFF8A00, 0xFF5CDB4E, 0xFF118A3A}),
	CIRCUIT_BOARD("Circuit Board", FillStyle.CIRCUIT, FrameStyle.RIVETED, CornerShape.SQUARE, Typeface.MONO,
		new int[]{0xF00B1410, 0xFF2C5A40, 0xFFD9B45A, 0xFFF4FFF4, 0xFF06100A},
		new int[]{0xFFFF5A4A, 0xFFFFB38A, 0xFF3AB8FF, 0xFFA8E8FF,
			0xFFFFC02E, 0xFFFFEFA0, 0xFF4DFF7A, 0xFFCFFFB0}),
	EQUALISER("Equaliser", FillStyle.COLUMNS, FrameStyle.NONE, CornerShape.SQUARE, Typeface.SMALL,
		new int[]{0x8C22242C, 0xFF000000, 0xFF000000, 0xFFFFFFFF, 0xFF101014},
		new int[]{0xFFFF3F6E, 0xFFFFA05C, 0xFF4F7BFF, 0xFF4FE3FF,
			0xFFFFB52E, 0xFFFFF06B, 0xFF29C98B, 0xFFB7F26B}),
	SCOREBOARD("Scoreboard", FillStyle.LAMPS, FrameStyle.HEAVY, CornerShape.SQUARE, Typeface.BOLD,
		new int[]{0xFF0C0C0E, 0xFF3A3A40, 0xFF606068, 0xFFFFFFFF, 0xFF0A0A0A},
		new int[]{0xFFFF3A24, 0xFFFF3A24, 0xFF38A8FF, 0xFF38A8FF,
			0xFFFFB000, 0xFFFFB000, 0xFF4CF04C, 0xFF4CF04C}),
	NIGHT_SKY("Night Sky", FillStyle.STARRY, FrameStyle.DOUBLE, CornerShape.ROUNDED, Typeface.SMALL,
		new int[]{0xD8080A1C, 0xFFC9CCE8, 0xFF141838, 0xFFFFFFFF, 0xFF080A1C},
		new int[]{0xFFA8326E, 0xFF3A0F3C, 0xFF3C5CC8, 0xFF10164C,
			0xFFB8782E, 0xFF40200F, 0xFF2E8C7C, 0xFF0B2C3A}),
	CANDY_TWIST("Candy Twist", FillStyle.TWIST, FrameStyle.HEAVY, CornerShape.PILL, Typeface.SMALL,
		new int[]{0xF0FCEBF2, 0xFFA84A78, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF6A2348},
		new int[]{0xFFFF5C7A, 0xFFFFFFFF, 0xFF5CB8F0, 0xFFFFFFFF,
			0xFFFFB13D, 0xFFFFF3C8, 0xFF5CCB8A, 0xFFFFFFFF}),
	HIGH_CONTRAST("High Contrast", FillStyle.FLAT, FrameStyle.HEAVY, CornerShape.SQUARE, Typeface.BOLD,
		new int[]{0xFF000000, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF000000},
		new int[]{0xFFD55E00, 0xFF6E3000, 0xFF0072B2, 0xFFA0D8FF,
			0xFFF0E442, 0xFF7A7200, 0xFF009E73, 0xFF9FFFE0},
		FillStyle.FLAT, FillStyle.STRIPES, FillStyle.CHEVRONS, FillStyle.HALFTONE),
	WATERCOLOUR("Watercolour", FillStyle.WASH, FrameStyle.NONE, CornerShape.RAGGED, Typeface.SERIF,
		new int[]{0xF0F4ECDC, 0xFF000000, 0xFF000000, 0xFFFFFDF4, 0xFF4A3B32},
		new int[]{0xFFD9534F, 0xFF8E2A3A, 0xFF4A90C4, 0xFF214A86,
			0xFFE0A23A, 0xFFA05A1C, 0xFF6BA368, 0xFF2F6A48}),
	STAINED_GLASS("Stained Glass", FillStyle.PANES, FrameStyle.HEAVY, CornerShape.TICKET, Typeface.SMALL,
		new int[]{0xF0181420, 0xFF2A2630, 0xFF55505E, 0xFFFFFFFF, 0xFF14101A},
		new int[]{0xFFE0203A, 0xFFF08A2C, 0xFF2A4FD8, 0xFF38C0E0,
			0xFFF2B21A, 0xFFF2E27A, 0xFF1E9A50, 0xFFA8D83A}),
	STONE_TABLET("Stone Tablet", FillStyle.CHISELLED, FrameStyle.STONE, CornerShape.SQUARE, Typeface.REGULAR,
		new int[]{0xF0302E2B, 0xFF8A857A, 0xFFB4AFA3, 0xFFFFF8E6, 0xFF1A1815},
		new int[]{0xFFA8443A, 0xFF7E2C26, 0xFF3F8E8C, 0xFF276462,
			0xFFC09038, 0xFF8C6420, 0xFF6F8E3E, 0xFF4A6426}),
	PARCHMENT_LEDGER("Parchment Ledger", FillStyle.HATCHED, FrameStyle.NONE, CornerShape.RAGGED, Typeface.SERIF,
		new int[]{0xFFE6D3A3, 0xFF000000, 0xFF000000, 0xFFFFF6DC, 0xFF3E2A14},
		new int[]{0xFF9C2A1E, 0xFFD98A6A, 0xFF1F4E79, 0xFF8FB0C8,
			0xFFA8690C, 0xFFE8BE6A, 0xFF3F6B22, 0xFFA8C080}),
	BRONZE_RIVET("Bronze Rivet", FillStyle.BRUSHED, FrameStyle.RIVETED, CornerShape.CHAMFER, Typeface.REGULAR,
		new int[]{0xF02A1C12, 0xFF9C6430, 0xFFD9A05A, 0xFFFFF1DC, 0xFF22140A},
		new int[]{0xFFB8402C, 0xFF6E1E14, 0xFF4C8C9C, 0xFF1E4A58,
			0xFFD8A03C, 0xFF865A14, 0xFF7C9440, 0xFF42541C}),
	RUNE_PLATE("Rune Plate", FillStyle.GLYPHS, FrameStyle.DOUBLE, CornerShape.CHAMFER, Typeface.BOLD,
		new int[]{0xF0101C24, 0xFF4FA9BC, 0xFF17323C, 0xFFE8FBFF, 0xFF08141A},
		new int[]{0xFFB04058, 0xFF5E1A34, 0xFF3E9CC0, 0xFF145070,
			0xFFB89A4C, 0xFF6A4E1C, 0xFF46A888, 0xFF145848}),
	DRAGONSCALE("Dragonscale", FillStyle.SCALES, FrameStyle.SPIKED, CornerShape.POINTED, Typeface.BOLD,
		new int[]{0xF01A0808, 0xFF8E1B16, 0xFFE0683C, 0xFFFFF0E0, 0xFF1A0606},
		new int[]{0xFFD8301E, 0xFF7A0C10, 0xFF8A5AD8, 0xFF38186E,
			0xFFE89A24, 0xFF8A3C08, 0xFF86B82A, 0xFF34560C}),
	GILDED_ALTAR("Gilded Altar", FillStyle.GLOSS, FrameStyle.GILDED, CornerShape.TICKET, Typeface.REGULAR,
		new int[]{0xF02A1A20, 0xFFE0AE3C, 0xFF8A5A10, 0xFFFFFBEA, 0xFF2A1608},
		new int[]{0xFFD0143C, 0xFF6A0420, 0xFFE8E4F4, 0xFF9A94C0,
			0xFFF0A818, 0xFFA05C04, 0xFF14A468, 0xFF045034}),
	CRYPT_BONE("Crypt Bone", FillStyle.CRACKED, FrameStyle.BONE, CornerShape.SQUARE, Typeface.REGULAR,
		new int[]{0xF0181614, 0xFFDED3B4, 0xFFA8987A, 0xFFF6F0DC, 0xFF14110E},
		new int[]{0xFF8C3A34, 0xFF562220, 0xFF5E7288, 0xFF38465A,
			0xFFA08A54, 0xFF685632, 0xFF66785A, 0xFF3C4A34}),
	SWAMP_LANTERN("Swamp Lantern", FillStyle.SMOKE, FrameStyle.WOODEN, CornerShape.SQUARE, Typeface.REGULAR,
		new int[]{0xF0121810, 0xFF5A4A2C, 0xFF8A7446, 0xFFF2FFD8, 0xFF0C1208},
		new int[]{0xFFD8643C, 0xFF7A2418, 0xFF3CA8A0, 0xFF14504C,
			0xFFD8C83C, 0xFF6E5C10, 0xFF7CD848, 0xFF2A6414}),
	DESERT_OBELISK("Desert Obelisk", FillStyle.BANDS, FrameStyle.STONE, CornerShape.TAPERED, Typeface.REGULAR,
		new int[]{0xF04A3820, 0xFFD2B074, 0xFFF0D8A4, 0xFFFFF8E0, 0xFF3A2810},
		new int[]{0xFFB8482C, 0xFFF0C060, 0xFF1F9C98, 0xFFF0D890,
			0xFFD89830, 0xFF7A4214, 0xFF4C9058, 0xFFF0D080}),
	FROZEN_KEEP("Frozen Keep", FillStyle.FACETS, FrameStyle.ICICLES, CornerShape.SQUARE, Typeface.SMALL,
		new int[]{0xE0203448, 0xFFA8CCE4, 0xFFDDF2FF, 0xFFFFFFFF, 0xFF14283C},
		new int[]{0xFFE06A86, 0xFFA8305C, 0xFF58B0F0, 0xFF2660B8,
			0xFFE8C880, 0xFFA07C48, 0xFF68D0B0, 0xFF20846C}),
	LAVA_FORGE("Lava Forge", FillStyle.MOLTEN, FrameStyle.HEAVY, CornerShape.CHAMFER, Typeface.BOLD,
		new int[]{0xF0100C0C, 0xFF34282A, 0xFF5A4648, 0xFFFFF4E0, 0xFF180806},
		new int[]{0xFFFF4A14, 0xFFFFD84A, 0xFF3A8CFF, 0xFFB8F0FF,
			0xFFFFA010, 0xFFFFF6A0, 0xFF4CD02C, 0xFFE0FF90}),
	ABYSSAL_RIFT("Abyssal Rift", FillStyle.SMOKE, FrameStyle.GLOW, CornerShape.PILL, Typeface.SMALL,
		new int[]{0xF00A0412, 0xFF3A1660, 0xFF9A3CF0, 0xFFF8ECFF, 0xFF10041C},
		new int[]{0xFFD02878, 0xFF5A0850, 0xFF6A5CFF, 0xFF28108C,
			0xFFD88A3C, 0xFF6A1C4C, 0xFF38C8A8, 0xFF1C3480}),
	CRYSTAL_SPIRE("Crystal Spire", FillStyle.GEM, FrameStyle.HAIRLINE, CornerShape.POINTED, Typeface.SMALL,
		new int[]{0xD8243038, 0xFFE4F4F4, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF18262C},
		new int[]{0xFFF07890, 0xFFB83868, 0xFF60CCE8, 0xFF2878B8,
			0xFFF0D070, 0xFFC08C30, 0xFF78DCA0, 0xFF2C9468}),
	POTION_VIAL("Potion Vial", FillStyle.LIQUID, FrameStyle.GLASS, CornerShape.PILL, Typeface.SMALL,
		new int[]{0xB01C2830, 0xFFB8D8E0, 0xFFE8F8FF, 0xFFFFFFFF, 0xFF101C22},
		new int[]{0xFFE82840, 0xFFA00C2C, 0xFF28C8C0, 0xFF0C7888,
			0xFFF0A828, 0xFFB8640C, 0xFF88D028, 0xFF3C880C}),
	WOODEN_SIGNPOST("Wooden Signpost", FillStyle.WOOD, FrameStyle.WOODEN, CornerShape.SQUARE, Typeface.REGULAR,
		new int[]{0xF02C1E12, 0xFF7A5230, 0xFFA87848, 0xFFFFF4DC, 0xFF24160A},
		new int[]{0xFFB8503C, 0xFF8A3022, 0xFF5088A0, 0xFF2E5C74,
			0xFFD0A048, 0xFF9C7024, 0xFF789450, 0xFF4E6830}),
	CLAN_BANNER("Clan Banner", FillStyle.WOVEN, FrameStyle.STITCHED, CornerShape.SWALLOWTAIL, Typeface.BOLD,
		new int[]{0xF0282430, 0xFF4A3A28, 0xFFE8C870, 0xFFFFFFFF, 0xFF1C1418},
		new int[]{0xFFB82034, 0xFF8A1020, 0xFF2850A8, 0xFF183480,
			0xFFD8A020, 0xFFA87410, 0xFF1E7A44, 0xFF10562C}),
	DWARVEN_GAUGE("Dwarven Gauge", FillStyle.GRADIENT, FrameStyle.GAUGE, CornerShape.ROUNDED, Typeface.REGULAR,
		new int[]{0xFFF0E6CC, 0xFFB08434, 0xFF2E2010, 0xFFFFFFFF, 0xFF2A1C0C},
		new int[]{0xFFE05A44, 0xFFB02C20, 0xFF4C98C8, 0xFF246A9C,
			0xFFECB43C, 0xFFC08014, 0xFF78B050, 0xFF48802C}),
	SAILORS_ROPE("Sailor's Rope", FillStyle.CHEVRONS, FrameStyle.ROPE, CornerShape.ROUNDED, Typeface.REGULAR,
		new int[]{0xF0142438, 0xFFDCC08C, 0xFF9A7844, 0xFFFFFFFF, 0xFF0C1828},
		new int[]{0xFFD03A34, 0xFFA82420, 0xFF2E68A8, 0xFF1E4C84,
			0xFFE8D8A8, 0xFFC4A868, 0xFF3C9C84, 0xFF247864}),
	TEMPLE_MOSAIC("Temple Mosaic", FillStyle.TILES, FrameStyle.DOUBLE, CornerShape.SQUARE, Typeface.SERIF,
		new int[]{0xF03A3430, 0xFFE8DCC0, 0xFF8A6A3C, 0xFFFFFCF0, 0xFF2A2018},
		new int[]{0xFFC83A28, 0xFF7C1C1C, 0xFF2888A8, 0xFF184868,
			0xFFE0A030, 0xFFA85C1C, 0xFF5C9840, 0xFF2C5C34}),
	PRAYER_BEADS("Prayer Beads", FillStyle.BEADS, FrameStyle.NONE, CornerShape.PILL, Typeface.REGULAR,
		new int[]{0xA0282420, 0xFF000000, 0xFF000000, 0xFFFFFFFF, 0xFF18120E},
		new int[]{0xFFC83030, 0xFFF0C050, 0xFF3898D0, 0xFFF0E8D0,
			0xFFD89028, 0xFF7C2C10, 0xFF489848, 0xFFF0D060}),
	WILD_HONEY("Wild Honey", FillStyle.HONEYCOMB, FrameStyle.HAIRLINE, CornerShape.ROUNDED, Typeface.SMALL,
		new int[]{0xF0281A08, 0xFF6A4410, 0xFFE0A030, 0xFFFFFBE8, 0xFF281604},
		new int[]{0xFFE85838, 0xFFA82C1C, 0xFF50A8B8, 0xFF206C84,
			0xFFFFC02C, 0xFFD87C08, 0xFF98B838, 0xFF587C14}),
	GOTHIC_IRON("Gothic Iron", FillStyle.GRADIENT, FrameStyle.SPIKED, CornerShape.SQUARE, Typeface.SERIF,
		new int[]{0xF00E0C12, 0xFF4A4854, 0xFF8C8898, 0xFFF4EEE4, 0xFF0C0A10},
		new int[]{0xFFA81428, 0xFF3E040E, 0xFF4838A0, 0xFF180C48,
			0xFFA87430, 0xFF422408, 0xFF587C1C, 0xFF1C3004}),
	ARROW_FLIGHT("Arrow Flight", FillStyle.CHEVRONS, FrameStyle.NONE, CornerShape.ARROW, Typeface.BOLD,
		new int[]{0xB81E2026, 0xFF000000, 0xFF000000, 0xFFFFFFFF, 0xFF101010},
		new int[]{0xFFFF4D5A, 0xFFB81E34, 0xFF3CB4FF, 0xFF1668C4,
			0xFFFFCE3A, 0xFFDA8A10, 0xFF5FE07A, 0xFF1E9A48}),
	KNIGHTS_SABRE("Knight's Sabre", FillStyle.GEM, FrameStyle.INSET, CornerShape.TAPERED, Typeface.SERIF,
		new int[]{0xF01C2026, 0xFF8E97A3, 0xFFE4EAF0, 0xFFFFFFFF, 0xFF14181E},
		new int[]{0xFFC8485A, 0xFF74182C, 0xFF6C94C8, 0xFF2C4C88,
			0xFFC8B070, 0xFF80642C, 0xFF7CAC84, 0xFF34644C}),
	ROYAL_VELVET("Royal Velvet", FillStyle.WOVEN, FrameStyle.GILDED, CornerShape.PILL, Typeface.REGULAR,
		new int[]{0xF01E0A24, 0xFFD8B04C, 0xFF8C5C14, 0xFFFFF6E0, 0xFF1C0A20},
		new int[]{0xFFA81448, 0xFF7C0C34, 0xFF5A34B0, 0xFF3E2084,
			0xFFC07818, 0xFF8E5410, 0xFF1C7C68, 0xFF105448}),
	MARBLE_HALL("Marble Hall", FillStyle.CRACKED, FrameStyle.DOUBLE, CornerShape.SQUARE, Typeface.SERIF,
		new int[]{0xF04A4A50, 0xFFE8E4DA, 0xFFB89448, 0xFFFFFFFF, 0xFF2A2830},
		new int[]{0xFFE8A8A4, 0xFFC47874, 0xFFA8C4E0, 0xFF7494BC,
			0xFFEAD8A4, 0xFFC8AC6C, 0xFFB0D4B0, 0xFF7CA884}),
	OLD_INTERFACE("Old Interface", FillStyle.FLAT, FrameStyle.INSET, CornerShape.SQUARE, Typeface.SMALL,
		new int[]{0xFF3E3529, 0xFF5D5447, 0xFF85775F, 0xFFFFFF00, 0xFF000000},
		new int[]{0xFFB01E1E, 0xFFB01E1E, 0xFF1E9696, 0xFF1E9696,
			0xFFC8A000, 0xFFC8A000, 0xFF1E8C1E, 0xFF1E8C1E});

	private final String label;
	private final FillStyle fill;
	private final FrameStyle frame;
	private final CornerShape shape;
	private final Typeface typeface;
	/** Background, frame, frame accent, text, text outline. */
	private final int[] surroundings;
	/** Colour and accent of each bar, in the order of {@link BarType}. */
	private final int[] palette;
	/** A different fill per bar, or empty. */
	private final FillStyle[] fills;

	Theme(String label)
	{
		this(label, null, null, null, null, null, null);
	}

	Theme(String label, FillStyle fill, FrameStyle frame, CornerShape shape, Typeface typeface, int[] surroundings,
		int[] palette, FillStyle... fills)
	{
		this.label = label;
		this.fill = fill;
		this.frame = frame;
		this.shape = shape;
		this.typeface = typeface;
		this.surroundings = surroundings;
		this.palette = palette;
		this.fills = fills;
	}

	/** The look of one bar. SAME_AS_MAIN returns the default theme's look. */
	public BarStyle style(BarType type)
	{
		if (this == SAME_AS_MAIN)
		{
			return CLEAN_FLAT.style(type);
		}
		int bar = type.ordinal();
		return BarStyle.builder()
			.fill(fills.length > 0 ? fills[bar] : fill)
			.frame(frame)
			.shape(shape)
			.color(color(palette[2 * bar]))
			.accent(color(palette[2 * bar + 1]))
			.background(color(surroundings[0]))
			.frameColor(color(surroundings[1]))
			.frameAccent(color(surroundings[2]))
			.textColor(color(surroundings[3]))
			.textOutline(color(surroundings[4]))
			.font(typeface.font())
			.animated(true)
			.build();
	}

	private static Color color(int argb)
	{
		return new Color(argb, true);
	}

	@Override
	public String toString()
	{
		return label;
	}
}
