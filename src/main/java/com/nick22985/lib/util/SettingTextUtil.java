package com.nick22985.lib.util;

import com.nick22985.lib.config.BoolSettingType;
import com.nick22985.lib.config.DoubleSettingType;
import com.nick22985.lib.config.EnumSettingType;
import com.nick22985.lib.config.IntSettingType;
import com.nick22985.lib.config.Setting;
import com.nick22985.lib.config.SettingType;
import com.nick22985.lib.config.StringListSettingType;
import com.nick22985.lib.config.StringMapSettingType;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class SettingTextUtil {
	private SettingTextUtil() {
	}

	public static String format(Setting<?> setting) {
		return format(setting, setting.get());
	}

	@SuppressWarnings("unchecked")
	public static <T> String format(Setting<T> setting, Object value) {
		Object json = setting.type().toJson((T) value);
		if (json instanceof List<?> list) {
			List<String> parts = new ArrayList<>();
			for (Object element : list) {
				parts.add(String.valueOf(element));
			}
			return String.join(", ", parts);
		}
		if (json instanceof Map<?, ?> map) {
			List<String> parts = new ArrayList<>();
			for (Map.Entry<?, ?> entry : map.entrySet()) {
				parts.add(entry.getKey() + "=" + entry.getValue());
			}
			return String.join(", ", parts);
		}
		return String.valueOf(json);
	}

	public static Object parse(SettingType<?> type, String text) {
		String value = text.trim();
		if (type instanceof BoolSettingType) {
			String lower = value.toLowerCase(Locale.ROOT);
			if (lower.equals("true") || lower.equals("on") || lower.equals("yes")) {
				return Boolean.TRUE;
			}
			if (lower.equals("false") || lower.equals("off") || lower.equals("no")) {
				return Boolean.FALSE;
			}
			throw new IllegalArgumentException("expected on or off");
		}
		if (type instanceof IntSettingType || type instanceof DoubleSettingType) {
			try {
				return Double.parseDouble(value);
			} catch (NumberFormatException e) {
				throw new IllegalArgumentException("expected number");
			}
		}
		if (type instanceof StringListSettingType) {
			return SettingControlUtil.splitList(value);
		}
		if (type instanceof StringMapSettingType) {
			return SettingControlUtil.splitMap(value);
		}
		return value;
	}

	public static <T> void apply(Setting<T> setting, String text) {
		setting.set(setting.type().fromJson(parse(setting.type(), text)));
	}

	public static List<String> suggestions(Setting<?> setting) {
		SettingType<?> type = setting.type();
		if (type instanceof BoolSettingType) {
			return List.of("on", "off");
		}
		if (type instanceof EnumSettingType<?> enumType) {
			List<String> out = new ArrayList<>();
			for (Enum<?> constant : enumType.values()) {
				out.add(constant.name().toLowerCase(Locale.ROOT));
			}
			return out;
		}
		return List.of(format(setting));
	}
}
