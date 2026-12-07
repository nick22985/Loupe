package com.nick22985.designer.glyph;

import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record FontSource(String type, String file, int ascent, int height, List<int[]> rows, Map<Integer, Integer> advances, String reference) {
	public static FontSource bitmap(String file, int ascent, int height, List<int[]> rows) {
		return new FontSource("bitmap", file, ascent, height, rows, Map.of(), "");
	}

	public static FontSource space(Map<Integer, Integer> advances) {
		return new FontSource("space", "", 0, 0, List.of(), advances, "");
	}

	public static FontSource reference(String id) {
		return new FontSource("reference", "", 0, 0, List.of(), Map.of(), id);
	}

	public static FontSource other(String type) {
		return new FontSource(type, "", 0, 0, List.of(), Map.of(), "");
	}
}
