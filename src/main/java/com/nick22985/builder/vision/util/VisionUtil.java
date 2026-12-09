package com.nick22985.builder.vision.util;

import com.nick22985.lib.util.NumberUtil;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class VisionUtil {
	private static final int DAY_LENGTH = 24000;
	private static final Map<String, Integer> NAMED_TIMES = new LinkedHashMap<>();

	static {
		NAMED_TIMES.put("sunrise", 23000);
		NAMED_TIMES.put("day", 1000);
		NAMED_TIMES.put("noon", 6000);
		NAMED_TIMES.put("sunset", 12000);
		NAMED_TIMES.put("night", 13000);
		NAMED_TIMES.put("midnight", 18000);
	}

	public static final List<String> TIME_NAMES = List.copyOf(NAMED_TIMES.keySet());

	private VisionUtil() {
	}

	public static OptionalInt parseTime(String input) {
		Integer named = NAMED_TIMES.get(input.toLowerCase(Locale.ROOT));
		if (named != null) {
			return OptionalInt.of(named);
		}
		Integer ticks = NumberUtil.parseInt(input);
		return ticks == null ? OptionalInt.empty() : OptionalInt.of(Math.floorMod(ticks, DAY_LENGTH));
	}
}
