package com.nick22985.packettools.packets.util;

import com.nick22985.lib.platform.PacketField;
import com.nick22985.lib.platform.PacketMessage;
import com.nick22985.packettools.packets.FieldRow;
import com.nick22985.packettools.packets.PacketEntry;
import com.nick22985.packettools.packets.PacketKind;
import com.nick22985.packettools.packets.PacketRow;
import com.nick22985.packettools.packets.TypeRow;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class PacketViewUtil {
	private static final String VANILLA = "minecraft:";
	private static final int SUMMARY_LIMIT = 160;
	private static final String SEPARATOR = ", ";

	private PacketViewUtil() {
	}

	public static String display(String name) {
		return name.startsWith(VANILLA) ? name.substring(VANILLA.length()) : name;
	}

	public static String summary(PacketMessage message) {
		if (!message.bundleHeader() || message.fields().isEmpty()) {
			return PacketViewUtil.summary(message.fields());
		}
		StringBuilder out = new StringBuilder();
		for (PacketField part : message.fields().get(0).children()) {
			if (out.length() >= SUMMARY_LIMIT) {
				break;
			}
			if (out.length() > 0) {
				out.append(SEPARATOR);
			}
			out.append(PacketViewUtil.display(part.value()));
		}
		return out.toString();
	}

	public static String summary(List<PacketField> fields) {
		StringBuilder out = new StringBuilder();
		for (PacketField field : fields) {
			if (out.length() >= SUMMARY_LIMIT) {
				break;
			}
			if (out.length() > 0) {
				out.append(SEPARATOR);
			}
			out.append(PacketViewUtil.summary(field));
		}
		return out.toString();
	}

	private static String summary(PacketField field) {
		if (!field.node() || field.children().get(0).name().startsWith("[")) {
			return field.value();
		}
		return field.value() + "(" + PacketViewUtil.summary(field.children()) + ")";
	}

	public static List<FieldRow> flatten(List<PacketField> fields) {
		List<FieldRow> rows = new ArrayList<>();
		PacketViewUtil.flatten(rows, fields, 0);
		return rows;
	}

	private static void flatten(List<FieldRow> rows, List<PacketField> fields, int depth) {
		for (PacketField field : fields) {
			rows.add(new FieldRow(field, depth));
			PacketViewUtil.flatten(rows, field.children(), depth + 1);
		}
	}

	public static List<PacketRow> group(List<PacketMessage> messages, boolean repeats) {
		List<PacketRow> rows = new ArrayList<>();
		for (PacketMessage message : messages) {
			int last = rows.size() - 1;
			if (repeats && last >= 0 && PacketViewUtil.same(rows.get(last).message(), message)) {
				rows.set(last, new PacketRow(message, rows.get(last).count() + 1));
			} else {
				rows.add(new PacketRow(message, 1));
			}
		}
		return rows;
	}

	private static boolean same(PacketMessage first, PacketMessage second) {
		return first.incoming() == second.incoming() && first.name().equals(second.name()) && first.bundleId() == second.bundleId();
	}

	public static boolean sameBundle(List<PacketRow> rows, int index, int other) {
		return rows.get(index).message().bundled() && other >= 0 && other < rows.size() && rows.get(index).message().bundleId() == rows.get(other).message().bundleId();
	}

	public static List<TypeRow> types(List<PacketEntry> entries) {
		Map<PacketKind, List<PacketEntry>> kinds = new EnumMap<>(PacketKind.class);
		for (PacketEntry entry : entries) {
			kinds.computeIfAbsent(PacketKind.of(entry.name()), kind -> new ArrayList<>()).add(entry);
		}
		List<TypeRow> rows = new ArrayList<>();
		for (Map.Entry<PacketKind, List<PacketEntry>> kind : kinds.entrySet()) {
			int hidden = 0;
			for (PacketEntry entry : kind.getValue()) {
				if (entry.hidden()) {
					hidden++;
				}
			}
			rows.add(new TypeRow(kind.getKey(), null, hidden, kind.getValue().size()));
			for (PacketEntry entry : kind.getValue()) {
				rows.add(new TypeRow(kind.getKey(), entry, entry.hidden() ? 1 : 0, 1));
			}
		}
		return rows;
	}

	public static List<String> names(List<TypeRow> rows, PacketKind kind) {
		List<String> names = new ArrayList<>();
		for (TypeRow row : rows) {
			if (!row.group() && row.kind() == kind) {
				names.add(row.entry().name());
			}
		}
		return names;
	}
}
