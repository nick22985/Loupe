package com.nick22985.designer.glyph;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.util.JsonUtil;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class FontJsonUtil {
	private FontJsonUtil() {
	}

	public static String fontId(String resource) {
		int colon = resource.indexOf(':');
		String namespace = colon < 0 ? "minecraft" : resource.substring(0, colon);
		String path = colon < 0 ? resource : resource.substring(colon + 1);
		if (path.startsWith("font/")) {
			path = path.substring(5);
		}
		if (path.endsWith(".json")) {
			path = path.substring(0, path.length() - 5);
		}
		return namespace + ":" + path;
	}

	public static String resource(String font) {
		String id = normalize(font);
		int colon = id.indexOf(':');
		return id.substring(0, colon) + ":font/" + id.substring(colon + 1) + ".json";
	}

	public static String normalize(String id) {
		if (id == null || id.isEmpty()) {
			return "minecraft:default";
		}
		return id.indexOf(':') < 0 ? "minecraft:" + id : id;
	}

	public static List<FontSource> parse(String json) {
		List<FontSource> out = new ArrayList<>();
		Map<String, Object> root;
		try {
			root = JsonUtil.parseObject(json);
		} catch (JsonException e) {
			return out;
		}
		if (!(root.get("providers") instanceof List<?> providers)) {
			return out;
		}
		for (Object entry : providers) {
			if (entry instanceof Map<?, ?> provider) {
				out.add(provider(provider));
			}
		}
		return out;
	}

	private static FontSource provider(Map<?, ?> provider) {
		String type = text(provider.get("type"));
		if (type.startsWith("minecraft:")) {
			type = type.substring(10);
		}
		switch (type) {
			case "bitmap":
				return FontSource.bitmap(text(provider.get("file")), number(provider.get("ascent"), 7), number(provider.get("height"), 8), rows(provider.get("chars")));
			case "space":
				return FontSource.space(advances(provider.get("advances")));
			case "reference":
				return FontSource.reference(normalize(text(provider.get("id"))));
			default:
				return FontSource.other(type);
		}
	}

	private static List<int[]> rows(Object value) {
		List<int[]> rows = new ArrayList<>();
		if (value instanceof List<?> list) {
			for (Object row : list) {
				rows.add(text(row).codePoints().toArray());
			}
		}
		return rows;
	}

	private static Map<Integer, Integer> advances(Object value) {
		Map<Integer, Integer> out = new LinkedHashMap<>();
		if (value instanceof Map<?, ?> map) {
			for (Map.Entry<?, ?> entry : map.entrySet()) {
				String key = text(entry.getKey());
				if (!key.isEmpty() && key.codePointCount(0, key.length()) == 1) {
					out.put(key.codePointAt(0), (int) Math.round(number(entry.getValue(), 0d)));
				}
			}
		}
		return out;
	}

	private static String text(Object value) {
		return value instanceof String string ? string : "";
	}

	private static int number(Object value, int fallback) {
		return value instanceof Number number ? number.intValue() : fallback;
	}

	private static double number(Object value, double fallback) {
		return value instanceof Number number ? number.doubleValue() : fallback;
	}
}
