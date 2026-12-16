package com.nick22985.forensics.api;

import java.time.Instant;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record Lookup(String kind, String command, int radius, Instant at) {
	public static final String AREA = "area";
	public static final String PLAYER = "player";
	public static final String BEFORE = "before";
	public static final String AFTER = "after";
	public static final String TRACE = "trace";
}
