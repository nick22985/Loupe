package com.nick22985.lib.util;

import com.nick22985.lib.ui.PixelImage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PixelImageUtil {
	public static final long MAX_PIXELS = 4096L * 4096L;

	private PixelImageUtil() {
	}

	public static PixelImage decode(byte[] bytes) {
		if (bytes == null) {
			return null;
		}
		BufferedImage image;
		try {
			image = ImageIO.read(new ByteArrayInputStream(bytes));
		} catch (IOException | RuntimeException e) {
			return null;
		}
		if (image == null || (long) image.getWidth() * image.getHeight() > MAX_PIXELS) {
			return null;
		}
		PixelImage out = new PixelImage(image.getWidth(), image.getHeight());
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				out.pixel(x, y, image.getRGB(x, y));
			}
		}
		return out;
	}

	public static PixelImage crop(PixelImage source, int x, int y, int width, int height) {
		PixelImage out = new PixelImage(width, height);
		for (int row = 0; row < height; row++) {
			for (int column = 0; column < width; column++) {
				int sourceX = x + column;
				int sourceY = y + row;
				if (sourceX < source.width() && sourceY < source.height()) {
					out.pixel(column, row, source.pixel(sourceX, sourceY));
				}
			}
		}
		return out;
	}
}
