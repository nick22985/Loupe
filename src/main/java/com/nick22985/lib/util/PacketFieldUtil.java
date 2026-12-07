package com.nick22985.lib.util;

import com.nick22985.lib.platform.PacketField;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class PacketFieldUtil {
	private static final String INDENT = "  ";

	private PacketFieldUtil() {
	}

	public static String text(List<PacketField> fields) {
		StringBuilder out = new StringBuilder();
		PacketFieldUtil.append(out, fields, 0);
		return out.toString();
	}

	public static String text(PacketField field) {
		if (!field.node()) {
			return field.value();
		}
		StringBuilder out = new StringBuilder(field.value());
		out.append('\n');
		PacketFieldUtil.append(out, field.children(), 1);
		return out.toString().strip();
	}

	private static void append(StringBuilder out, List<PacketField> fields, int depth) {
		for (PacketField field : fields) {
			if (out.length() > 0) {
				out.append('\n');
			}
			out.append(INDENT.repeat(depth)).append(field.name()).append(" = ").append(field.value());
			PacketFieldUtil.append(out, field.children(), depth + 1);
		}
	}

	public static boolean contains(List<PacketField> fields, String needle) {
		if (needle.isEmpty()) {
			return true;
		}
		for (PacketField field : fields) {
			if (field.value().toLowerCase(Locale.ROOT).contains(needle) || PacketFieldUtil.contains(field.children(), needle)) {
				return true;
			}
		}
		return false;
	}
}
