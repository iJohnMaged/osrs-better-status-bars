package com.barwright.ui;

import com.barwright.options.BarDirection;
import com.barwright.theme.BarModel;
import com.barwright.theme.BarPainter;
import com.barwright.theme.Theme;
import com.barwright.vitals.BarType;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/** One theme in the gallery, with its bars drawn by the same code that draws them in game. */
class ThemeCard extends JPanel
{
	private static final Color TRANSPARENT = new Color(0, 0, 0, 0);
	private static final double[] SAMPLE_VALUES = {0.8, 0.55, 0.9, 0.5};
	private static final int BAR_HEIGHT = 16;
	private static final int GAP = 4;

	private final Theme theme;

	ThemeCard(Theme theme, Consumer<Theme> onPick)
	{
		this.theme = theme;
		setLayout(new BorderLayout(0, 4));

		JLabel name = new JLabel(theme.toString());
		name.setFont(FontManager.getRunescapeSmallFont());
		name.setForeground(Color.WHITE);
		add(name, BorderLayout.NORTH);
		if (theme != Theme.SAME_AS_MAIN)
		{
			add(new Sample(theme), BorderLayout.CENTER);
		}

		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				onPick.accept(theme);
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				setBackground(ColorScheme.DARKER_GRAY_HOVER_COLOR);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				setBackground(ColorScheme.DARKER_GRAY_COLOR);
			}
		});
		setBackground(ColorScheme.DARKER_GRAY_COLOR);
		setPicked(false);
	}

	Theme getTheme()
	{
		return theme;
	}

	void setPicked(boolean picked)
	{
		setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createLineBorder(picked ? ColorScheme.BRAND_ORANGE : ColorScheme.DARKER_GRAY_COLOR, 2),
			BorderFactory.createEmptyBorder(5, 6, 6, 6)));
	}

	/** Two rows of two bars, painted once when first scrolled into view. */
	private static class Sample extends JComponent
	{
		private final Theme theme;
		private BufferedImage image;

		Sample(Theme theme)
		{
			this.theme = theme;
			setPreferredSize(new Dimension(0, 2 * BAR_HEIGHT + GAP));
		}

		@Override
		protected void paintComponent(Graphics graphics)
		{
			if (getWidth() <= 0 || getHeight() <= 0)
			{
				return;
			}
			if (image == null || image.getWidth() != getWidth())
			{
				image = paintSample(theme, getWidth(), 2 * BAR_HEIGHT + GAP);
			}
			graphics.drawImage(image, 0, 0, null);
		}
	}

	static BufferedImage paintSample(Theme theme, int width, int height)
	{
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		int barWidth = (width - GAP) / 2;
		for (BarType type : BarType.values())
		{
			int i = type.ordinal();
			double value = SAMPLE_VALUES[i];
			BarModel model = BarModel.builder()
				.value(value)
				.preview(value)
				.previewDelayed(value)
				.regen(-1)
				.gainColor(TRANSPARENT)
				.lossColor(TRANSPARENT)
				.wasteColor(TRANSPARENT)
				.regenColor(TRANSPARENT)
				.warningColor(TRANSPARENT)
				.build();
			Graphics2D part = (Graphics2D) g.create();
			part.translate(i % 2 * (barWidth + GAP), i / 2 * (BAR_HEIGHT + GAP));
			new BarPainter().paint(part, theme.style(type), model, BarDirection.RIGHT, barWidth, BAR_HEIGHT);
			part.dispose();
		}
		g.dispose();
		return image;
	}
}
