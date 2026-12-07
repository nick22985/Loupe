package com.nick22985.lib.util;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.json.JsonReader;
import com.nick22985.lib.json.JsonWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class JsonUtil {
	private JsonUtil() {
	}

	public static Object parse(String input) throws JsonException {
		return new JsonReader(input, false).read();
	}

	public static Object parse(String input, boolean lenient) throws JsonException {
		return new JsonReader(input, lenient).read();
	}

	@SuppressWarnings("unchecked")
	public static Map<String, Object> parseObject(String input) throws JsonException {
		Object value = parse(input, true);
		if (!(value instanceof Map)) {
			throw new JsonException("Expected a JSON object", 0);
		}
		return (Map<String, Object>) value;
	}

	public static String write(Object value) {
		return JsonWriter.COMPACT.write(value);
	}

	public static String canonical(Object value) {
		return JsonWriter.COMPACT.write(sorted(value));
	}

	private static Object sorted(Object value) {
		if (value instanceof Map<?, ?> map) {
			Map<String, Object> out = new TreeMap<>();
			for (Map.Entry<?, ?> entry : map.entrySet()) {
				out.put(String.valueOf(entry.getKey()), sorted(entry.getValue()));
			}
			return out;
		}
		if (value instanceof List<?> list) {
			List<Object> out = new ArrayList<>();
			for (Object item : list) {
				out.add(sorted(item));
			}
			return out;
		}
		return value;
	}

	public static String pretty(Object value) {
		return JsonWriter.PRETTY.write(value);
	}

	public static String quote(String value) {
		StringBuilder out = new StringBuilder();
		JsonWriter.COMPACT.quote(value, out);
		return out.toString();
	}
}
