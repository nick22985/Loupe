package com.nick22985.nbteditor.tabs.display;

import com.nick22985.lib.data.AnimationFrame;
import com.nick22985.lib.data.TextureAnimation;
import com.nick22985.lib.platform.ResourceService;
import com.nick22985.lib.ui.PixelImage;
import com.nick22985.lib.util.PixelImageUtil;
import com.nick22985.lib.util.TextureAnimationUtil;
import java.util.HashMap;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class TextureFrames {
	private final String id;
	private final PixelImage sheet;
	private final TextureAnimation animation;
	private final Map<Integer, PixelImage> frames = new HashMap<>();

	private TextureFrames(String id, PixelImage sheet, TextureAnimation animation) {
		this.id = id;
		this.sheet = sheet;
		this.animation = animation;
	}

	public static TextureFrames load(ResourceService resources, String id) {
		PixelImage sheet = PixelImageUtil.decode(resources.bytes(id));
		if (sheet == null) {
			return null;
		}
		return new TextureFrames(id, sheet, TextureAnimationUtil.parse(resources.read(id + ".mcmeta"), sheet.width(), sheet.height()));
	}

	public String id() {
		return this.id;
	}

	public String label() {
		String path = this.id.substring(this.id.indexOf(':') + 1);
		String bare = path.startsWith("textures/") ? path.substring("textures/".length()) : path;
		return this.id.substring(0, this.id.indexOf(':') + 1) + (bare.endsWith(".png") ? bare.substring(0, bare.length() - 4) : bare);
	}

	public TextureAnimation animation() {
		return this.animation;
	}

	public int sheetWidth() {
		return this.sheet.width();
	}

	public int sheetHeight() {
		return this.sheet.height();
	}

	public AnimationFrame step(int position) {
		return this.animation.frames().get(position);
	}

	public PixelImage frame(int position) {
		int index = this.step(position).index();
		return this.frames.computeIfAbsent(index, key -> {
			int columns = this.animation.columns(this.sheet.width());
			return PixelImageUtil.crop(this.sheet, key % columns * this.animation.frameWidth(), key / columns * this.animation.frameHeight(), this.animation.frameWidth(),
				this.animation.frameHeight());
		});
	}

	public void close() {
		for (PixelImage image : this.frames.values()) {
			image.close();
		}
		this.frames.clear();
	}
}
