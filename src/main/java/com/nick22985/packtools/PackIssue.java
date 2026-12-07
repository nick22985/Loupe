package com.nick22985.packtools;

import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record PackIssue(String kind, List<String> paths, int width, int height, long bytes, long amount) {
	public static final String BROKEN = "broken";
	public static final String MISSING = "missing";
	public static final String INVALID_PATH = "invalid_path";
	public static final String LARGE = "large";
	public static final String ANIMATED = "animated";
	public static final String DUPLICATE = "duplicate";
	public static final String DUPLICATE_CONFIG = "duplicate_config";
	public static final String VANILLA = "vanilla";
	public static final String HIDDEN = "hidden";
	public static final String UNUSED = "unused";
	public static final String JUNK = "junk";
	public static final String BLOATED = "bloated";
	public static final String UNSTREAMED = "unstreamed";
	public static final String STEREO = "stereo";
	public static final String SHADERS = "shaders";
	public static final String ATLAS = "atlas";
	public static final List<String> KINDS = List.of(BROKEN, MISSING, INVALID_PATH, LARGE, ANIMATED, DUPLICATE, DUPLICATE_CONFIG, VANILLA, HIDDEN, UNUSED, JUNK, BLOATED,
		UNSTREAMED, STEREO, SHADERS, ATLAS);
}
