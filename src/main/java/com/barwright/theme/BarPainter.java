package com.barwright.theme;

import com.barwright.options.BarDirection;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Paints bars from a style. One instance per bar: it caches the expensive layers and redraws
 * them only when style, size or direction change.
 */
public class BarPainter
{
	private static final Color DELAYED_EDGE = new Color(255, 255, 255, 110);
	private static final Color EDGE = new Color(255, 255, 255, 220);
	private static final Color EDGE_SHADOW = new Color(0, 0, 0, 150);
	/** A gain colour closer than this to the empty part or the fill cannot be told from it. */
	private static final double TOO_ALIKE = 1.8;

	/** Length of the waste mark on a square end. Small, as a long one covers the fill and the bar looks emptier. */
	private static final int WASTE_LENGTH = 4;
	/** Fewest pixels of it, for thin bars. */
	private static final int WASTE_AREA = 30;

	private BarStyle style;
	private BarDirection direction;
	private int width;
	private int height;

	/** Halo, background and unlit pieces. */
	private BufferedImage under;
	private BufferedImage full;
	private BufferedImage frame;
	/** The strip the regeneration line runs along. */
	private Shape regenLane;
	/** The inner outline in the fill's space. */
	private Shape fillOutline;
	private BufferedImage regenLine;
	private Color regenColor;
	/** Whole bar, for painting see-through; made when first needed. */
	private BufferedImage composed;
	private Color gainSource;
	private Color gainTint;
	private Shape outer;
	private Shape inner;
	/** Share of the bar the waste mark takes. */
	private double wasteShare;
	/** Where the fill goes, on screen. */
	private Rectangle area;
	/** From the fill's space to the screen. */
	private AffineTransform fillSpace;
	private Color[] shades;
	private final Map<Integer, BufferedImage> tints = new HashMap<>();
	private Color warningSource;
	private Color warningTint;

	/**
	 * Paints at 0,0 with everything equally see-through. Painting each layer with its own opacity
	 * instead would let the background show through the fill.
	 */
	public void paint(Graphics2D g, BarStyle style, BarModel model, BarDirection direction, int width, int height, float opacity)
	{
		if (opacity >= 1)
		{
			composed = null;
			paint(g, style, model, direction, width, height);
			return;
		}
		if (width <= 0 || height <= 0)
		{
			return;
		}
		if (composed == null || composed.getWidth() != width || composed.getHeight() != height)
		{
			composed = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		}
		Graphics2D whole = composed.createGraphics();
		whole.setComposite(AlphaComposite.Clear);
		whole.fillRect(0, 0, width, height);
		whole.setComposite(AlphaComposite.SrcOver);
		paint(whole, style, model, direction, width, height);
		whole.dispose();

		Composite before = g.getComposite();
		g.setComposite(AlphaComposite.SrcOver.derive(alphaOf(before) * opacity));
		g.drawImage(composed, 0, 0, null);
		g.setComposite(before);
	}

	/** Paints at 0,0. Width and height include the frame. */
	public void paint(Graphics2D g, BarStyle style, BarModel model, BarDirection direction, int width, int height)
	{
		if (width <= 0 || height <= 0)
		{
			return;
		}
		if (width != this.width || height != this.height || direction != this.direction || !style.equals(this.style))
		{
			build(style, direction, width, height);
		}

		g.drawImage(under, 0, 0, null);

		double value = model.getValue();
		slice(g, full, 0, value);
		if (style.isAnimated() && style.getFill().motion() != Motion.NONE && value > 0)
		{
			paintMotion(g, model);
		}

		Shape clip = g.getClip();
		boolean overlays = model.getPreview() != value || model.getPreviewDelayed() > model.getPreview()
			|| model.isWasted();
		if (overlays)
		{
			g.clip(inner);
			paintPreview(g, model, value);
			if (model.isWasted())
			{
				double from = 1 - wasteShare;
				// No line in front of it: that would look like where the bar ends up
				band(g, model.getWasteColor(), from, 1);
			}
			g.setClip(clip);
		}
		if (model.getRegen() > 0)
		{
			slice(g, regenLine(model.getRegenColor()), 0, model.getRegen());
		}

		g.drawImage(frame, 0, 0, null);

		if (model.getWarning() > 0)
		{
			paintWarning(g, model);
		}
	}

	/** The part of the bar that fills up, in the same space as {@link #paint}. */
	public static Rectangle fillArea(BarStyle style, BarDirection direction, int width, int height)
	{
		int size = Math.min(width, height);
		int inset = style.getFrame().inset(size);
		int nub = style.getFrame().nub(size);
		Rectangle area = new Rectangle(inset, inset, Math.max(0, width - 2 * inset), Math.max(0, height - 2 * inset));
		switch (direction)
		{
			case LEFT:
				area.x += nub;
				area.width -= nub;
				break;
			case DOWN:
				area.height -= nub;
				break;
			case UP:
			case VERTICAL_CENTRE:
				area.y += nub;
				area.height -= nub;
				break;
			default:
				area.width -= nub;
		}
		return area;
	}

	private void paintPreview(Graphics2D g, BarModel model, double value)
	{
		double preview = model.getPreview();
		if (preview < value)
		{
			band(g, model.getLossColor(), preview, value);
			edge(g, EDGE, preview);
		}
		else if (preview > value)
		{
			// Lit-up fill added after the current one. A faded one looks like fill that was taken away
			ghost(g, value, preview, 0.9f);
			band(g, gainTint(model.getGainColor()), value, preview);
			edge(g, EDGE, preview);
			edge(g, EDGE, value);
		}
		double delayed = model.getPreviewDelayed();
		if (delayed > preview)
		{
			Color gain = gainTint(model.getGainColor());
			if (gain != null)
			{
				band(g, Colors.fade(gain, 0.4), preview, delayed);
			}
			ghost(g, preview, delayed, 0.3f);
			edge(g, DELAYED_EDGE, delayed);
		}
	}

	/** The fill itself, faded, so a preview keeps the theme's look. */
	private void ghost(Graphics2D g, double from, double to, float strength)
	{
		Composite before = g.getComposite();
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alphaOf(before) * strength));
		slice(g, full, from, to);
		g.setComposite(before);
	}

	private static float alphaOf(Composite composite)
	{
		return composite instanceof AlphaComposite ? ((AlphaComposite) composite).getAlpha() : 1;
	}

	/** Separate pieces with no plate or frame: colour goes on the pieces, not on a box around them. */
	private boolean loosePieces()
	{
		return style.getFill().isPieces() && inner == outer;
	}

	/** The pieces in one solid colour. Kept by colour without alpha, which pulses. */
	private BufferedImage tinted(Color color)
	{
		return tints.computeIfAbsent(color.getRGB() & 0xFFFFFF, rgb ->
		{
			BufferedImage image = image();
			Graphics2D g = image.createGraphics();
			g.drawImage(full, 0, 0, null);
			g.setComposite(AlphaComposite.SrcIn);
			g.setColor(new Color(rgb));
			g.fillRect(0, 0, width, height);
			g.dispose();
			return image;
		});
	}

	/** The gain colour, or a deep shade of the bar's own where that would vanish on a light background or fill. */
	private Color gainTint(Color gain)
	{
		if (gain == null || gain.equals(gainSource))
		{
			return gain == null ? null : gainTint;
		}
		gainSource = gain;
		Color empty = style.getBackground();
		Color own = Colors.dark(style.getColor(), 0.65);
		gainTint = empty.getAlpha() > 100 && Colors.contrast(gain, empty) < TOO_ALIKE
			|| Colors.contrast(gain, style.getColor()) < TOO_ALIKE
			? new Color(own.getRed(), own.getGreen(), own.getBlue(), gain.getAlpha()) : gain;
		return gainTint;
	}

	private BufferedImage regenLine(Color color)
	{
		if (regenLine == null || !color.equals(regenColor))
		{
			regenColor = color;
			regenLine = image();
			Graphics2D g = graphics(regenLine);
			g.transform(fillSpace);
			// A dark line beside it keeps it readable on light fills
			g.setColor(Colors.fade(Color.BLACK, 0.45));
			g.fill(AffineTransform.getTranslateInstance(0, -1).createTransformedShape(regenLane));
			g.setColor(color);
			g.fill(regenLane);
			g.dispose();
		}
		return regenLine;
	}

	private void paintWarning(Graphics2D g, BarModel model)
	{
		Color color = model.getWarningColor();
		if (loosePieces())
		{
			band(g, Colors.fade(color, Math.min(1, model.getWarning())), 0, 1);
			return;
		}
		Object hint = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
		Shape clip = g.getClip();
		Stroke stroke = g.getStroke();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		if (!color.equals(warningSource))
		{
			warningSource = color;
			warningTint = Colors.fade(color, 0.32);
		}
		double strength = Math.min(1, model.getWarning());
		g.setColor(Colors.fade(warningTint, strength));
		g.fill(outer);
		// Strongest at the rim
		g.clip(outer);
		g.setColor(Colors.fade(color, strength));
		g.setStroke(new BasicStroke(across() >= 10 ? 4 : 2));
		g.draw(outer);
		g.setStroke(stroke);
		g.setClip(clip);
		if (hint != null)
		{
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, hint);
		}
	}

	private void paintMotion(Graphics2D g, BarModel model)
	{
		Graphics2D live = (Graphics2D) g.create();
		clipTo(live, model.getValue());
		live.clip(inner);
		live.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		live.transform(fillSpace);
		int rise = direction.isHorizontal() ? 0 : direction == BarDirection.DOWN ? -1 : 1;
		style.getFill().motion().paint(live, shades, length(), across(), rise, model.getNowMillis());
		live.dispose();
	}

	private void clipTo(Graphics2D g, double value)
	{
		int[] span = span(0, value);
		if (direction.isHorizontal())
		{
			g.clipRect(span[0], area.y, span[1], area.height);
		}
		else
		{
			g.clipRect(area.x, span[0], area.width, span[1]);
		}
	}

	private int length()
	{
		return direction.isHorizontal() ? area.width : area.height;
	}

	private int across()
	{
		return direction.isHorizontal() ? area.height : area.width;
	}

	private boolean centred()
	{
		return direction == BarDirection.HORIZONTAL_CENTRE || direction == BarDirection.VERTICAL_CENTRE;
	}

	/** Pixels from the start for a fraction. Something is never drawn as nothing, nor nearly full as full. */
	private int pixels(double fraction)
	{
		int length = length();
		if (fraction <= 0 || length <= 0)
		{
			return 0;
		}
		if (fraction >= 1)
		{
			return length;
		}
		return Math.max(1, Math.min(length - 1, (int) Math.round(fraction * length)));
	}

	/** Start and size on screen of the stretch between two fractions; for centred bars from must be 0. */
	private int[] span(double from, double to)
	{
		int a = pixels(from);
		int b = pixels(to);
		int origin = direction.isHorizontal() ? area.x : area.y;
		if (centred())
		{
			return new int[]{origin + (length() - b) / 2, b};
		}
		boolean backwards = direction == BarDirection.LEFT || direction == BarDirection.UP;
		return new int[]{backwards ? origin + length() - b : origin + a, b - a};
	}

	private void slice(Graphics2D g, Image image, double from, double to)
	{
		if (centred() && from > 0)
		{
			int[] whole = span(0, to);
			int[] hole = span(0, from);
			copy(g, image, whole[0], hole[0] - whole[0]);
			copy(g, image, hole[0] + hole[1], whole[0] + whole[1] - hole[0] - hole[1]);
			return;
		}
		int[] span = span(from, to);
		copy(g, image, span[0], span[1]);
	}

	private void copy(Graphics2D g, Image image, int at, int size)
	{
		if (size <= 0)
		{
			return;
		}
		if (direction.isHorizontal())
		{
			g.drawImage(image, at, 0, at + size, height, at, 0, at + size, height, null);
		}
		else
		{
			g.drawImage(image, 0, at, width, at + size, 0, at, width, at + size, null);
		}
	}

	private void band(Graphics2D g, Color color, double from, double to)
	{
		if (color == null)
		{
			return;
		}
		if (loosePieces())
		{
			Composite before = g.getComposite();
			g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alphaOf(before) * color.getAlpha() / 255f));
			slice(g, tinted(color), from, to);
			g.setComposite(before);
			return;
		}
		g.setColor(color);
		if (centred() && from > 0)
		{
			int[] whole = span(0, to);
			int[] hole = span(0, from);
			block(g, whole[0], hole[0] - whole[0]);
			block(g, hole[0] + hole[1], whole[0] + whole[1] - hole[0] - hole[1]);
			return;
		}
		int[] span = span(from, to);
		block(g, span[0], span[1]);
	}

	private void block(Graphics2D g, int at, int size)
	{
		if (size <= 0)
		{
			return;
		}
		if (direction.isHorizontal())
		{
			g.fillRect(at, area.y, size, area.height);
		}
		else
		{
			g.fillRect(area.x, at, area.width, size);
		}
	}

	/** A crisp line where a fraction ends. */
	private void edge(Graphics2D g, Color color, double fraction)
	{
		if (fraction <= 0 || fraction >= 1)
		{
			return;
		}
		g.setColor(color);
		int[] span = span(0, fraction);
		boolean backwards = direction == BarDirection.LEFT || direction == BarDirection.UP;
		if (centred() || backwards)
		{
			block(g, span[0], 1);
			g.setColor(EDGE_SHADOW);
			block(g, span[0] - 1, 1);
			g.setColor(color);
		}
		if (centred() || !backwards)
		{
			block(g, span[0] + span[1] - 1, 1);
			g.setColor(EDGE_SHADOW);
			block(g, span[0] + span[1], 1);
		}
	}

	private void build(BarStyle style, BarDirection direction, int width, int height)
	{
		this.style = style;
		this.direction = direction;
		this.width = width;
		this.height = height;
		tints.clear();
		regenLine = null;
		gainSource = null;
		area = fillArea(style, direction, width, height);
		shades = style.getFill().motion().shades(style);

		boolean horizontal = direction.isHorizontal();
		int length = horizontal ? width : height;
		int thickness = horizontal ? height : width;
		FrameStyle frameStyle = style.getFrame();
		int size = Math.min(width, height);
		int margin = frameStyle.margin(size);
		int border = frameStyle.border(size);
		int nub = frameStyle.nub(size);

		AffineTransform along = along(direction, width, height);
		Shape silhouette = AffineTransform.getTranslateInstance(margin, margin)
			.createTransformedShape(style.getShape().create(Math.max(1, length - 2 * margin - nub), Math.max(1, thickness - 2 * margin)));
		outer = along.createTransformedShape(silhouette);
		if (border > 0)
		{
			Area within = new Area(outer);
			within.subtract(new Area(new BasicStroke(2f * border, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER).createStrokedShape(outer)));
			inner = within;
		}
		else
		{
			inner = outer;
		}

		fillSpace = new AffineTransform(along);
		fillSpace.translate(margin + border, margin + border);
		fillOutline = new AffineTransform(upright()).createTransformedShape(
			AffineTransform.getTranslateInstance(-fillSpace.getTranslateX(), -fillSpace.getTranslateY()).createTransformedShape(inner));
		double regenWidth = across() >= 14 ? 2 : 1;
		double regenFrom = style.getFill() == FillStyle.RULE ? Fills.ruleWidth(across()) + 1 : 0;
		regenLane = Canvas.lane(fillOutline, regenFrom, regenWidth);

		full = paintFill(style.getColor(), style.getAccent());
		under = image();
		frame = image();
		Graphics2D underG = graphics(under);
		Graphics2D frameG = graphics(frame);
		// Frames go first underneath: halos and spikes sit behind the plate
		frameStyle.paint(new FrameCanvas(frameG, underG, outer, inner, style, width, height, horizontal, along));
		boolean bare = border == 0;
		if (!style.getFill().isPieces() || !bare)
		{
			underG.setColor(style.getBackground());
			underG.fill(outer);
		}
		if (style.getFill().isPieces())
		{
			Color unlit = bare ? style.getBackground() : Colors.light(style.getBackground(), 0.13);
			underG.drawImage(paintFill(unlit, Colors.dark(unlit, 0.2)), 0, 0, null);
		}
		underG.dispose();
		frameG.dispose();
		wasteShare = wasteShare();
	}

	/** Ends that are pointed, notched or partly under the frame need a longer mark for the same amount of colour. */
	private double wasteShare()
	{
		int length = length();
		int across = across();
		int most = length / (centred() ? 16 : 8);
		// Loose pieces and thin lines only paint part of the height
		int enough = Math.max(WASTE_AREA, WASTE_LENGTH * across / (loosePieces() ? 2 : 1));
		int mark = 0;
		int covered = 0;
		while (mark < most && covered < enough)
		{
			boolean atStart = direction == BarDirection.LEFT || direction == BarDirection.UP || direction == BarDirection.VERTICAL_CENTRE;
			int at = atStart ? mark : length - 1 - mark;
			for (int i = 0; i < across; i++)
			{
				int x = area.x + (direction.isHorizontal() ? at : i);
				int y = area.y + (direction.isHorizontal() ? i : at);
				boolean painted = loosePieces() ? full.getRGB(x, y) >>> 24 > 127 : inner.contains(x + 0.5, y + 0.5);
				covered += painted && frame.getRGB(x, y) >>> 24 < 128 ? 1 : 0;
			}
			mark++;
		}
		return (centred() ? 2.0 : 1.0) * Math.max(1, mark) / Math.max(1, length);
	}

	/** The transform from "fills towards positive x" to the screen. */
	private static AffineTransform along(BarDirection direction, int width, int height)
	{
		switch (direction)
		{
			case LEFT:
				return new AffineTransform(-1, 0, 0, 1, width, 0);
			case UP:
			case VERTICAL_CENTRE:
				return new AffineTransform(0, -1, 1, 0, 0, height);
			case DOWN:
				return new AffineTransform(0, 1, 1, 0, 0, 0);
			default:
				return new AffineTransform();
		}
	}

	private BufferedImage paintFill(Color color, Color accent)
	{
		BufferedImage image = image();
		if (area.width <= 0 || area.height <= 0)
		{
			return image;
		}
		Graphics2D g = graphics(image);
		g.clip(new Rectangle2D.Double(area.x, area.y, area.width, area.height));
		g.transform(fillSpace);
		style.getFill().paint(new Canvas(g, length(), across(), color, accent, upright(), fillOutline));
		g.dispose();

		// Cut to the inner outline with a smooth edge
		BufferedImage mask = image();
		Graphics2D m = graphics(mask);
		m.setColor(Color.BLACK);
		m.fill(inner);
		m.dispose();
		g = image.createGraphics();
		g.setComposite(AlphaComposite.DstIn);
		g.drawImage(mask, 0, 0, null);
		g.dispose();
		return image;
	}

	private AffineTransform upright()
	{
		// The turn or mirroring of the fill's space is its own inverse, or a quarter turn whose inverse is its transpose
		return new AffineTransform(fillSpace.getScaleX(), fillSpace.getShearX(), fillSpace.getShearY(), fillSpace.getScaleY(), 0, 0);
	}

	private BufferedImage image()
	{
		return new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
	}

	private Graphics2D graphics(BufferedImage image)
	{
		Graphics2D g = image.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
			style.getShape().isPixelated() ? RenderingHints.VALUE_ANTIALIAS_OFF : RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		return g;
	}
}
