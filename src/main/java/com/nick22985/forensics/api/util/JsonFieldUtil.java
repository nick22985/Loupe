package com.nick22985.forensics.api.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class JsonFieldUtil {
	private JsonFieldUtil() {
	}

	public static String string(Map<String, Object> json, String key, String fallback) {
		Object value = json.get(key);
		return value instanceof String text ? text : value instanceof Number || value instanceof Boolean ? value.toString() : fallback;
	}

	public static boolean bool(Map<String, Object> json, String key, boolean fallback) {
		Object value = json.get(key);
		return value instanceof Boolean flag ? flag : fallback;
	}

	public static double number(Map<String, Object> json, String key, double fallback) {
		Object value = json.get(key);
		return value instanceof Number number ? number.doubleValue() : fallback;
	}

	public static List<String> strings(Map<String, Object> json, String key) {
		List<String> out = new ArrayList<>();
		if (json.get(key) instanceof List<?> list) {
			for (Object item : list) {
				if (item instanceof String text) {
					out.add(text);
				}
			}
		}
		return out;
	}

	public static Map<String, String> stringMap(Map<String, Object> json, String key) {
		Map<String, String> out = new LinkedHashMap<>();
		if (json.get(key) instanceof Map<?, ?> map) {
			for (Map.Entry<?, ?> entry : map.entrySet()) {
				if (entry.getKey() instanceof String name && entry.getValue() instanceof String text) {
					out.put(name, text);
				}
			}
		}
		return out;
	}

	@SuppressWarnings("unchecked")
	public static Map<String, Object> object(Map<String, Object> json, String key) {
		return json.get(key) instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
	}

	@SuppressWarnings("unchecked")
	public static List<Map<String, Object>> objects(Map<String, Object> json, String key) {
		List<Map<String, Object>> out = new ArrayList<>();
		if (json.get(key) instanceof List<?> list) {
			for (Object item : list) {
				if (item instanceof Map<?, ?> map) {
					out.add((Map<String, Object>) map);
				}
			}
		}
		return out;
	}
}
