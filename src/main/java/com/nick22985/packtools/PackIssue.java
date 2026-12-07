package com.nick22985.packtools;

import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record PackIssue(String kind, List<String> paths, int width, int height, long bytes, long amount) {
	public static final String LARGE = "large";
	public static final String ANIMATED = "animated";
	public static final String DUPLICATE = "duplicate";
	public static final String DUPLICATE_CONFIG = "duplicate_config";
	public static final String BLOATED = "bloated";
	public static final String UNSTREAMED = "unstreamed";
	public static final String SHADERS = "shaders";
	public static final String ATLAS = "atlas";
	public static final List<String> KINDS = List.of(LARGE, ANIMATED, DUPLICATE, DUPLICATE_CONFIG, BLOATED, UNSTREAMED, SHADERS, ATLAS);
}
