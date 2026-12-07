package com.nick22985.lib.util;

import com.nick22985.lib.data.AnimationFrame;
import com.nick22985.lib.data.TextureAnimation;
import com.nick22985.lib.json.JsonException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class TextureAnimationUtil {
	private TextureAnimationUtil() {
	}

	public static boolean animated(String mcmeta) {
		if (mcmeta == null) {
			return false;
		}
		try {
			return JsonUtil.parse(mcmeta, true) instanceof Map<?, ?> map && map.get("animation") instanceof Map;
		} catch (JsonException e) {
			return false;
		}
	}

	public static TextureAnimation parse(String mcmeta, int width, int height) {
		TextureAnimation still = new TextureAnimation(Math.max(1, width), Math.max(1, height), 1, List.of(new AnimationFrame(0, 1)), false);
		if (mcmeta == null || width <= 0 || height <= 0) {
			return still;
		}
		Object root;
		try {
			root = JsonUtil.parse(mcmeta, true);
		} catch (JsonException e) {
			return still;
		}
		if (!(root instanceof Map<?, ?> map) || !(map.get("animation") instanceof Map<?, ?> animation)) {
			return still;
		}
		Integer givenWidth = positive(animation.get("width"));
		Integer givenHeight = positive(animation.get("height"));
		int frameWidth;
		int frameHeight;
		if (givenWidth == null && givenHeight == null) {
			frameWidth = Math.min(width, height);
			frameHeight = frameWidth;
		} else {
			frameWidth = givenWidth == null ? width : givenWidth;
			frameHeight = givenHeight == null ? height : givenHeight;
		}
		if (frameWidth > width || frameHeight > height) {
			return still;
		}
		int sheetFrames = (width / frameWidth) * (height / frameHeight);
		Integer frametime = positive(animation.get("frametime"));
		int time = frametime == null ? 1 : frametime;
		List<AnimationFrame> frames = new ArrayList<>();
		if (animation.get("frames") instanceof List<?> list) {
			for (Object entry : list) {
				AnimationFrame frame = frame(entry, time);
				if (frame != null && frame.index() < sheetFrames) {
					frames.add(frame);
				}
			}
		}
		if (frames.isEmpty()) {
			for (int i = 0; i < sheetFrames; i++) {
				frames.add(new AnimationFrame(i, time));
			}
		}
		return new TextureAnimation(frameWidth, frameHeight, sheetFrames, List.copyOf(frames), Boolean.TRUE.equals(animation.get("interpolate")));
	}

	private static AnimationFrame frame(Object entry, int time) {
		if (entry instanceof Number number && number.intValue() >= 0) {
			return new AnimationFrame(number.intValue(), time);
		}
		if (entry instanceof Map<?, ?> map && map.get("index") instanceof Number index && index.intValue() >= 0) {
			Integer own = positive(map.get("time"));
			return new AnimationFrame(index.intValue(), own == null ? time : own);
		}
		return null;
	}

	private static Integer positive(Object value) {
		return value instanceof Number number && number.intValue() > 0 ? number.intValue() : null;
	}
}
