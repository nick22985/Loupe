package com.nick22985.forensics.render;

import com.nick22985.lib.util.ColorUtil;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record StyleRule(String selector, int colour, float width, double inset) {
	public static final String ANY = "*";
	public static final StyleRule FALLBACK = new StyleRule(ANY, 0xFFFF00FF, 1, 0);
	private static final float MAX_WIDTH = 10;
	private static final double MAX_INSET = 0.45;

	public static StyleRule parse(String line) throws StyleException {
		String[] parts = line.trim().split("\\s+");
		if (parts.length == 0 || parts[0].isEmpty()) {
			throw new StyleException("empty rule");
		}
		String selector = selector(parts[0]);
		int colour = FALLBACK.colour();
		float width = FALLBACK.width();
		double inset = FALLBACK.inset();
		for (int i = 1; i < parts.length; i++) {
			int eq = parts[i].indexOf('=');
			if (eq <= 0) {
				throw new StyleException("expected key=value but found " + parts[i]);
			}
			String key = parts[i].substring(0, eq).toLowerCase(Locale.ROOT);
			String value = parts[i].substring(eq + 1);
			switch (key) {
				case "colour", "color" -> {
					Integer parsed = ColorUtil.parseArgb(value);
					if (parsed == null) {
						throw new StyleException("bad colour " + value);
					}
					colour = parsed;
				}
				case "width" -> width = (float) number(key, value, 0.5, MAX_WIDTH);
				case "inset" -> inset = number(key, value, 0, MAX_INSET);
				default -> throw new StyleException("unknown key " + key);
			}
		}
		return new StyleRule(selector, colour, width, inset);
	}

	public boolean tag() {
		return this.selector.startsWith("#");
	}

	public String format() {
		StringBuilder out = new StringBuilder(this.selector).append(" colour=").append(ColorUtil.toArgbHex(this.colour));
		out.append(" width=").append(this.width % 1 == 0 ? Integer.toString((int) this.width) : Float.toString(this.width));
		if (this.inset > 0) {
			out.append(" inset=").append(this.inset);
		}
		return out.toString();
	}

	private static String selector(String raw) {
		String selector = raw.toLowerCase(Locale.ROOT);
		if (selector.equals(ANY)) {
			return selector;
		}
		boolean tag = selector.startsWith("#");
		String id = tag ? selector.substring(1) : selector;
		if (id.isEmpty()) {
			return selector;
		}
		return (tag ? "#" : "") + (id.contains(":") ? id : "minecraft:" + id);
	}

	private static double number(String key, String value, double min, double max) throws StyleException {
		try {
			double parsed = Double.parseDouble(value);
			if (parsed < min || parsed > max) {
				throw new StyleException(key + " must be between " + min + " and " + max);
			}
			return parsed;
		} catch (NumberFormatException e) {
			throw new StyleException("bad " + key + " " + value);
		}
	}
}
