package com.nick22985.lib.util;

import java.nio.charset.StandardCharsets;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class HexUtil {
	private static final int ROW = 16;
	private static final char[] DIGITS = "0123456789abcdef".toCharArray();

	private HexUtil() {
	}

	public static String dump(byte[] data) {
		StringBuilder out = new StringBuilder();
		for (int offset = 0; offset < data.length; offset += ROW) {
			if (offset > 0) {
				out.append('\n');
			}
			out.append(String.format("%04x", offset)).append("  ");
			int end = Math.min(data.length, offset + ROW);
			for (int i = offset; i < offset + ROW; i++) {
				if (i < end) {
					out.append(DIGITS[(data[i] >> 4) & 0xF]).append(DIGITS[data[i] & 0xF]);
				} else {
					out.append("  ");
				}
				out.append(i == offset + ROW / 2 - 1 ? "  " : " ");
			}
			out.append(' ');
			for (int i = offset; i < end; i++) {
				out.append(HexUtil.printable(data[i]) ? (char) data[i] : '.');
			}
		}
		return out.toString();
	}

	public static String encode(byte[] data) {
		StringBuilder out = new StringBuilder(data.length * 2);
		for (byte value : data) {
			out.append(DIGITS[(value >> 4) & 0xF]).append(DIGITS[value & 0xF]);
		}
		return out.toString();
	}

	public static String text(byte[] data) {
		String decoded = new String(data, StandardCharsets.UTF_8);
		StringBuilder out = new StringBuilder(decoded.length());
		for (int i = 0; i < decoded.length(); i++) {
			char c = decoded.charAt(i);
			out.append(c == '\n' || c == '\t' || (c >= ' ' && c != 0x7F && c != '\uFFFD') ? c : '.');
		}
		return out.toString();
	}

	private static boolean printable(byte value) {
		return value >= 0x20 && value < 0x7F;
	}
}
