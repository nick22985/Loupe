package com.nick22985.nbteditor.tabs.display;

import com.nick22985.lib.platform.ResourceService;
import com.nick22985.lib.util.HashUtil;
import com.nick22985.lib.util.ItemModelUtil;
import com.nick22985.lib.util.PngUtil;
import com.nick22985.lib.util.TextureAnimationUtil;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record ModelTexture(String id, String pack, boolean found, int width, int height, int bytes, long hash, boolean animated) {
	public static ModelTexture load(ResourceService resources, String id) {
		byte[] bytes = resources.bytes(id);
		if (bytes == null) {
			return new ModelTexture(id, "", false, 0, 0, 0, 0, false);
		}
		int[] size = PngUtil.size(bytes);
		String pack = ItemModelUtil.packTitle(resources.pack(id));
		boolean animated = TextureAnimationUtil.animated(resources.read(id + ".mcmeta"));
		return new ModelTexture(id, pack, true, size == null ? 0 : size[0], size == null ? 0 : size[1], bytes.length, HashUtil.hash(bytes), animated);
	}

	public long pixels() {
		return (long) this.width * this.height;
	}

	public long memory() {
		return this.pixels() * 4L;
	}

	public boolean big() {
		return PngUtil.big(this.width, this.height);
	}

	public String label() {
		return ItemModelUtil.textureName(this.id);
	}
}
