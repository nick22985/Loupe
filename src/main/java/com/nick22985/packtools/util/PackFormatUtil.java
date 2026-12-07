package com.nick22985.packtools.util;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PackFormatUtil {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());
	private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
	private static final DateTimeFormatter NAME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss").withZone(ZoneId.systemDefault());
	private static final long KB = 1024L;
	private static final long MB = KB * 1024L;
	private static final long GB = MB * 1024L;

	private PackFormatUtil() {
	}

	public static String time(long millis) {
		return TIME.format(Instant.ofEpochMilli(millis));
	}

	public static String date(long millis) {
		return FULL.format(Instant.ofEpochMilli(millis));
	}

	public static String fileTime(long millis) {
		return NAME.format(Instant.ofEpochMilli(millis));
	}

	public static String duration(long nanos) {
		long abs = Math.abs(nanos);
		if (abs < 1_000_000L) {
			return String.format(Locale.ROOT, "%.2f ms", nanos / 1_000_000.0);
		}
		if (abs < 1_000_000_000L) {
			return (nanos / 1_000_000L) + " ms";
		}
		return String.format(Locale.ROOT, "%.2f s", nanos / 1_000_000_000.0);
	}

	public static String bytes(long bytes) {
		long abs = Math.abs(bytes);
		if (abs >= GB) {
			return String.format(Locale.ROOT, "%.2f GB", bytes / (double) GB);
		}
		if (abs >= MB) {
			return String.format(Locale.ROOT, "%.1f MB", bytes / (double) MB);
		}
		if (abs >= KB) {
			return String.format(Locale.ROOT, "%.1f KB", bytes / (double) KB);
		}
		return bytes + " B";
	}

	public static String pixels(long pixels) {
		if (pixels >= 1_000_000L) {
			return String.format(Locale.ROOT, "%.1f Mpx", pixels / 1_000_000.0);
		}
		if (pixels >= 1_000L) {
			return String.format(Locale.ROOT, "%.1f Kpx", pixels / 1_000.0);
		}
		return pixels + " px";
	}

	public static String signedDuration(long nanos) {
		return (nanos > 0 ? "+" : nanos < 0 ? "-" : "±") + PackFormatUtil.duration(Math.abs(nanos));
	}

	public static String signedBytes(long bytes) {
		return (bytes > 0 ? "+" : bytes < 0 ? "-" : "±") + PackFormatUtil.bytes(Math.abs(bytes));
	}

	public static String signed(long value) {
		return value > 0 ? "+" + value : String.valueOf(value);
	}

	public static String size(int width, int height) {
		return width + "×" + height;
	}

	public static String atlas(String id) {
		return id.replace("textures/atlas/", "").replaceFirst("\\.png$", "");
	}

	public static String stage(String name) {
		return name.startsWith("minecraft:") ? name.substring("minecraft:".length()) : name;
	}

	public static String cell(String text) {
		return text.replace("|", "\\|").replace('\n', ' ');
	}

	public static List<String> jvmFlags(List<String> arguments) {
		List<String> flags = new ArrayList<>();
		for (String argument : arguments) {
			if (argument.startsWith("-X") && !argument.contains("/") && !argument.contains("\\")) {
				flags.add(argument);
			}
		}
		return flags;
	}

	public static String percent(long part, long whole) {
		return whole <= 0 ? "0%" : Math.round(part * 100.0 / whole) + "%";
	}

	public static int ownFrame(List<String> frames) {
		for (int i = 0; i < frames.size(); i++) {
			String frame = frames.get(i);
			if (!frame.startsWith("java.") && !frame.startsWith("jdk.") && !frame.startsWith("sun.") && !frame.startsWith("com.sun.")) {
				return i;
			}
		}
		return 0;
	}

	public static String line(String text) {
		return text.replace("\r", "").replace('\n', ' ').replace('\t', ' ');
	}

	public static boolean serverPack(String id) {
		return id.equals("server") || id.startsWith("server/");
	}

	public static String serverTag(String id) {
		String tail = id.substring(id.lastIndexOf('/') + 1);
		return tail.equals("server") ? "" : tail.substring(0, Math.min(8, tail.length()));
	}

	public static boolean worldPack(String id) {
		return id.equals("world");
	}

	public static String localPack(String id) {
		return id.startsWith("file/") ? id.substring("file/".length()).replaceFirst("(?i)\\.zip$", "") : null;
	}

	public static String logger(String name) {
		int dot = name.lastIndexOf('.');
		return dot < 0 ? name : name.substring(dot + 1);
	}
}
