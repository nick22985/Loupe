package com.nick22985.lib.fabric.util;

import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.platform.AtlasInfo;
import java.util.ArrayList;
import java.util.List;
//? if >=1.19.3 {
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
//?} else {
/*import com.nick22985.lib.fabric.mixin.AtlasPreparationsAccessor;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
*///?}
import net.minecraft.resources.Identifier;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class McAtlasUtil {
	private static final int LIMITING = 20;

	private McAtlasUtil() {
	}

	//? if >=1.19.3 {
	public static void record(Identifier location, SpriteLoader.Preparations preparations, int requested, List<SpriteContents> sprites) {
		if (preparations == null || !LibRuntime.INSTANCE.reloads().active()) {
			return;
		}
		List<String> limiting = new ArrayList<>();
		int count = 0;
		for (SpriteContents sprite : sprites) {
			count += McAtlasUtil.limit(limiting, requested, sprite.name().toString(), sprite.width(), sprite.height());
		}
		LibRuntime.INSTANCE.reloads().atlas(new AtlasInfo(location.toString(), preparations.width(), preparations.height(), preparations.mipLevel(), requested, preparations.regions().size(), count, limiting));
	}
	//?} else {
	/*public static void record(Identifier location, TextureAtlas.Preparations preparations, int requested) {
		if (preparations == null || !LibRuntime.INSTANCE.reloads().active()) {
			return;
		}
		AtlasPreparationsAccessor access = (AtlasPreparationsAccessor) preparations;
		List<String> limiting = new ArrayList<>();
		int count = 0;
		for (TextureAtlasSprite sprite : access.nick22985lib$regions()) {
			count += McAtlasUtil.limit(limiting, requested, sprite.getName().toString(), sprite.getWidth(), sprite.getHeight());
		}
		LibRuntime.INSTANCE.reloads().atlas(new AtlasInfo(location.toString(), access.nick22985lib$width(), access.nick22985lib$height(), access.nick22985lib$mipLevel(), requested, access.nick22985lib$regions().size(), count, limiting));
	}
	*///?}

	private static int limit(List<String> out, int requested, String name, int width, int height) {
		int level = Integer.numberOfTrailingZeros(Math.min(Integer.lowestOneBit(Math.max(1, width)), Integer.lowestOneBit(Math.max(1, height))));
		if (level >= requested) {
			return 0;
		}
		if (out.size() < LIMITING) {
			out.add(name + " " + width + "x" + height + ", mip " + level);
		}
		return 1;
	}
}
