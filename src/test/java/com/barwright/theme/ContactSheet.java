package com.barwright.theme;

import com.barwright.options.BarDirection;
import com.barwright.vitals.BarType;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Draws every theme on a few pictures for looking over: ContactSheet [folder]. */
public class ContactSheet
{
	private static final int COLUMNS = 3;
	private static final int ROWS = 6;
	private static final int CELL_W = 480;
	private static final int CELL_H = 170;

	public static void main(String[] args) throws Exception
	{
		File folder = new File(args.length > 0 ? args[0] : "build");
		folder.mkdirs();
		sheets(folder, "themes-", false);
		sheets(folder, "states-", true);
	}

	private static void sheets(File folder, String name, boolean states) throws Exception
	{
		Theme[] themes = Theme.values();
		int perSheet = COLUMNS * ROWS;
		for (int from = 1, sheet = 1; from < themes.length; from += perSheet, sheet++)
		{
			BufferedImage image = new BufferedImage(COLUMNS * CELL_W, ROWS * CELL_H, BufferedImage.TYPE_INT_RGB);
			Graphics2D g = image.createGraphics();
			for (int i = from; i < Math.min(themes.length, from + perSheet); i++)
			{
				int cell = i - from;
				Graphics2D c = (Graphics2D) g.create(cell % COLUMNS * CELL_W, cell / COLUMNS * CELL_H, CELL_W, CELL_H);
				cell(c, themes[i], states);
				c.dispose();
			}
			ImageIO.write(image, "png", new File(folder, name + sheet + ".png"));
		}
	}

	private static void cell(Graphics2D g, Theme theme, boolean states)
	{
		// Something like the game behind the bars
		g.setColor(new Color(74, 92, 52));
		g.fillRect(0, 0, CELL_W, CELL_H);
		g.setColor(new Color(96, 88, 66));
		g.fillRect(CELL_W / 2, 0, CELL_W / 2, CELL_H);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
		g.setColor(Color.WHITE);
		g.drawString(theme.toString(), 10, 16);
		int y = 24;
		if (states)
		{
			states(g, theme);
			return;
		}
		for (BarType type : BarType.values())
		{
			BarModel.BarModelBuilder model = model(0.65);
			if (type == BarType.HITPOINTS)
			{
				model.preview(0.8).previewDelayed(0.9);
			}
			int h = type == BarType.SPECIAL_ATTACK ? 40 : 22;
			bar(g, theme, type, model.build(), BarDirection.RIGHT, 10, y, 280, h, "64 / 99");
			y += h + 5;
		}
		bar(g, theme, BarType.PRAYER, model(0.5).build(), BarDirection.RIGHT, 10, y + 2, 200, 7, "");
		int x = 305;
		for (BarType type : BarType.values())
		{
			int w = type == BarType.HITPOINTS ? 36 : 22;
			bar(g, theme, type, model(0.65).build(), BarDirection.UP, x, 14, w, 145, "");
			x += w + 8;
		}
		bar(g, theme, BarType.RUN_ENERGY, model(1).build(), BarDirection.UP, x, 14, 9, 145, "");
	}

	/** Rows: regeneration, gain with a later heal and waste, loss, warning. */
	private static void states(Graphics2D g, Theme theme)
	{
		BarModel[] models = {
			model(0.65).regen(1).build(),
			model(0.4).preview(0.6).previewDelayed(0.8).wasted(true).build(),
			model(0.65).preview(0.4).previewDelayed(0.4).build(),
			model(0.2).warning(1).build()};
		for (int i = 0; i < models.length; i++)
		{
			BarType type = BarType.values()[i];
			bar(g, theme, type, models[i], BarDirection.RIGHT, 10, 24 + i * 34, 280, i == 0 ? 30 : 22, "64 / 99");
			bar(g, theme, type, models[i], i % 2 == 0 ? BarDirection.UP : BarDirection.VERTICAL_CENTRE, 305 + i * 32, 14, 24, 145, "");
		}
	}

	static BarModel.BarModelBuilder model(double value)
	{
		return BarModel.builder().value(value).preview(value).previewDelayed(value).regen(-1)
			.gainColor(new Color(255, 255, 255, 130)).lossColor(new Color(255, 70, 40, 170))
			.wasteColor(new Color(255, 170, 0, 170)).regenColor(Color.WHITE)
			.warningColor(new Color(255, 40, 40, 170)).nowMillis(1234);
	}

	private static void bar(Graphics2D g, Theme theme, BarType type, BarModel model, BarDirection direction,
		int x, int y, int w, int h, String text)
	{
		BarStyle style = theme.style(type);
		Graphics2D b = (Graphics2D) g.create();
		b.translate(x, y);
		new BarPainter().paint(b, style, model, direction, w, h);
		if (style.getFont() != null)
		{
			b.setFont(style.getFont());
		}
		else
		{
			b.setFont(net.runelite.client.ui.FontManager.getRunescapeSmallFont());
		}
		FontMetrics m = b.getFontMetrics();
		int tx = (w - m.stringWidth(text)) / 2;
		int ty = (h - m.getHeight()) / 2 + m.getAscent();
		b.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
		b.setColor(style.getTextOutline());
		b.drawString(text, tx - 1, ty);
		b.drawString(text, tx + 1, ty);
		b.drawString(text, tx, ty - 1);
		b.drawString(text, tx, ty + 1);
		b.setColor(style.getTextColor());
		b.drawString(text, tx, ty);
		b.dispose();
	}
}
