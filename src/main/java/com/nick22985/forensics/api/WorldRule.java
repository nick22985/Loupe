package com.nick22985.forensics.api;

import java.util.regex.Pattern;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class WorldRule {
	private final String glob;
	private final String dimension;
	private final Pattern pattern;

	public WorldRule(String glob, String dimension) {
		this.glob = glob;
		this.dimension = dimension;
		String[] parts = glob.split("\\*", -1);
		StringBuilder regex = new StringBuilder();
		for (int i = 0; i < parts.length; i++) {
			if (i > 0) {
				regex.append(".*");
			}
			regex.append(Pattern.quote(parts[i]));
		}
		this.pattern = Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE);
	}

	public static WorldRule parse(String line) {
		int equals = line.indexOf('=');
		if (equals <= 0 || equals == line.length() - 1) {
			return null;
		}
		String glob = line.substring(0, equals).trim();
		String dimension = line.substring(equals + 1).trim();
		if (glob.isEmpty() || dimension.isEmpty()) {
			return null;
		}
		return new WorldRule(glob, dimension.indexOf(':') < 0 ? "minecraft:" + dimension : dimension);
	}

	public boolean matches(String world) {
		return this.pattern.matcher(world).matches();
	}

	public String glob() {
		return this.glob;
	}

	public String dimension() {
		return this.dimension;
	}

	@Override
	public String toString() {
		return this.glob + "=" + this.dimension;
	}
}
