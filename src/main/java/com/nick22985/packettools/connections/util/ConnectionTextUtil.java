package com.nick22985.packettools.connections.util;

import com.nick22985.lib.platform.ConnectionEvent;
import com.nick22985.lib.platform.ConnectionStep;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/15/26 for NBT-Editor
 */
public final class ConnectionTextUtil {
	private static final DateTimeFormatter LINE_TIME = DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneId.systemDefault());
	private static final DateTimeFormatter FULL_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
	private static final List<String> VANILLA = List.of("java.", "javax.", "jdk.", "sun.", "com.sun.", "io.netty.", "net.minecraft.", "com.mojang.", "org.spongepowered.", "net.fabricmc.", "com.nick22985.", "com.google.", "it.unimi.", "org.lwjgl.");
	private static final List<String> MIXIN_HANDLERS = List.of("handler$", "redirect$", "modify$", "wrapOperation$", "wrapWithCondition$", "localvar$");

	private ConnectionTextUtil() {
	}

	public static String origin(List<String> stack) {
		String mixin = null;
		for (String frame : stack) {
			String call = ConnectionTextUtil.call(frame);
			int dot = call.lastIndexOf('.');
			String type = dot < 0 ? call : call.substring(0, dot);
			String method = dot < 0 ? "" : call.substring(dot + 1);
			if (VANILLA.stream().noneMatch(type::startsWith)) {
				return call;
			}
			if (mixin == null && MIXIN_HANDLERS.stream().anyMatch(method::startsWith)) {
				String[] parts = method.split("\\$");
				if (parts.length >= 4) {
					mixin = parts[2] + " mixin in " + type.substring(type.lastIndexOf('.') + 1) + "." + parts[parts.length - 1];
				}
			}
		}
		return mixin;
	}

	private static String call(String frame) {
		int paren = frame.indexOf('(');
		String call = paren < 0 ? frame : frame.substring(0, paren);
		int slash = call.lastIndexOf('/');
		return slash < 0 ? call : call.substring(slash + 1);
	}

	public static String time(long millis) {
		return LINE_TIME.format(Instant.ofEpochMilli(millis));
	}

	public static String fullTime(long millis) {
		return FULL_TIME.format(Instant.ofEpochMilli(millis));
	}

	public static String step(ConnectionEvent event) {
		return event.step().name().toLowerCase(Locale.ROOT).replace('_', ' ');
	}

	public static String stepKey(ConnectionStep step) {
		return "step." + step.name().toLowerCase(Locale.ROOT);
	}

	public static String fileLine(ConnectionEvent event, String origin) {
		StringBuilder line = new StringBuilder();
		line.append(time(event.time())).append(' ');
		line.append(event.connection() == 0 ? "--" : "#" + event.connection()).append(' ');
		line.append(step(event));
		if (event.address() != null) {
			line.append(' ').append(event.address());
		}
		if (event.detail() != null) {
			line.append(": ").append(event.detail());
		}
		line.append("  [thread ").append(event.thread()).append(']');
		if (origin != null) {
			line.append(" [from ").append(origin).append(']');
		}
		line.append(System.lineSeparator());
		for (String frame : event.stack()) {
			line.append("        at ").append(frame).append(System.lineSeparator());
		}
		return line.toString();
	}
}
