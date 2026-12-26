package com.barwright.ui;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.util.ImageUtil;

/** Game icons scaled to the size they are drawn at. Client thread only. */
@Singleton
public class SpriteCache
{
	/** Sizes change while a bar is dragged; start over rather than keep them all. */
	private static final int MAX_ENTRIES = 256;

	private final SpriteManager spriteManager;
	private final Map<Long, BufferedImage> images = new HashMap<>();

	@Inject
	SpriteCache(SpriteManager spriteManager)
	{
		this.spriteManager = spriteManager;
	}

	/** Fits the icon in a square of the given size, keeping its shape. Null until the game has loaded it. */
	@Nullable
	BufferedImage get(int spriteId, int size)
	{
		long key = (long) spriteId << 32 | size;
		BufferedImage image = images.get(key);
		if (image == null)
		{
			BufferedImage sprite = spriteManager.getSprite(spriteId, 0);
			if (sprite == null)
			{
				return null;
			}
			if (images.size() >= MAX_ENTRIES)
			{
				images.clear();
			}
			image = fit(sprite, size);
			images.put(key, image);
		}
		return image;
	}

	public void clear()
	{
		images.clear();
	}

	static BufferedImage fit(BufferedImage sprite, int size)
	{
		int longest = Math.max(sprite.getWidth(), sprite.getHeight());
		if (longest == size)
		{
			return sprite;
		}
		int width = Math.max(1, Math.round((float) sprite.getWidth() * size / longest));
		int height = Math.max(1, Math.round((float) sprite.getHeight() * size / longest));
		if (size < longest)
		{
			return ImageUtil.resizeImage(sprite, width, height);
		}

		// Pixel art stays crisp only at whole multiples: go past the target, then shrink back
		int factor = (size + longest - 1) / longest;
		BufferedImage big = new BufferedImage(sprite.getWidth() * factor, sprite.getHeight() * factor, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = big.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		g.drawImage(sprite, 0, 0, big.getWidth(), big.getHeight(), null);
		g.dispose();
		return size % longest == 0 ? big : ImageUtil.resizeImage(big, width, height);
	}
}
