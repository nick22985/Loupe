package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.BlockId;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.EditItem;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.HoverAction;
import com.nick22985.lib.text.HoverEvent;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextSpan;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 12/13/26 for NBT-Editor
 */
public final class ItemUtil {
	private ItemUtil() {
	}

	public static EditItem find(Text line, String raw, BlockId block) {
		if (raw == null) {
			return null;
		}
		String wanted = SourceUtil.plain(raw).toLowerCase(Locale.ROOT);
		HoverEvent hover = null;
		StringBuilder covered = new StringBuilder();
		for (TextSpan span : line.flatten()) {
			HoverEvent next = span.style().hoverEvent();
			if (next != null && next.equals(hover)) {
				covered.append(span.text());
				continue;
			}
			EditItem item = matched(hover, covered, wanted, block);
			if (item != null) {
				return item;
			}
			hover = next;
			covered.setLength(0);
			covered.append(span.text());
		}
		return matched(hover, covered, wanted, block);
	}

	public static String key(EditItem item) {
		if (item == null) {
			return null;
		}
		String id = item.id();
		String uuid = item.uuid();
		if (id == null && uuid == null) {
			return item.name();
		}
		if (uuid == null) {
			return EditItem.ID_PREFIX + id;
		}
		return id == null ? EditItem.UUID_PREFIX + uuid : EditItem.ID_PREFIX + id + " " + EditItem.UUID_PREFIX + uuid;
	}

	public static EditItem fromKey(String key) {
		List<String> lines = new ArrayList<>();
		int uuid = key.indexOf(EditItem.UUID_PREFIX);
		if (key.startsWith(EditItem.ID_PREFIX)) {
			lines.add(key.substring(0, uuid < 0 ? key.length() : uuid).trim());
		}
		if (uuid >= 0) {
			lines.add(key.substring(uuid).trim());
		}
		return new EditItem(null, lines);
	}

	public static String tag(EditItem item) {
		if (item == null) {
			return "";
		}
		String id = item.id();
		if (id != null) {
			return " #" + id;
		}
		String uuid = item.uuid();
		return uuid == null ? "" : " " + uuid.substring(0, Math.min(8, uuid.length()));
	}

	public static boolean same(EditItem first, EditItem second) {
		if (first == null || second == null) {
			return first == second;
		}
		boolean identified = false;
		String id = first.id();
		String other = second.id();
		if (id != null && other != null) {
			if (!normal(id).equals(normal(other))) {
				return false;
			}
			identified = true;
		}
		String uuid = first.uuid();
		String otherUuid = second.uuid();
		if (uuid != null && otherUuid != null) {
			if (!normal(uuid).equals(normal(otherUuid))) {
				return false;
			}
			identified = true;
		}
		return identified || Objects.equals(first.name(), second.name());
	}

	public static boolean matches(EditItem wanted, EditItem shown) {
		if (wanted == null) {
			return true;
		}
		String id = wanted.id();
		String uuid = wanted.uuid();
		if (id == null && uuid == null) {
			return wanted.name() == null || shown != null && shown.matches(wanted.name());
		}
		if (shown == null) {
			return false;
		}
		boolean compared = false;
		String shownId = shown.id();
		if (id != null && shownId != null) {
			if (!normal(id).equals(normal(shownId))) {
				return false;
			}
			compared = true;
		}
		String shownUuid = shown.uuid();
		if (uuid != null && shownUuid != null) {
			if (!normal(uuid).equals(normal(shownUuid))) {
				return false;
			}
			compared = true;
		}
		return compared;
	}

	public static EditItem parse(String tooltip, BlockId block) {
		String[] rows = tooltip.split("\n");
		String name = rows.length == 0 ? "" : SourceUtil.plain(rows[0]);
		if (block != null && name.equalsIgnoreCase(block.path().replace('_', ' '))) {
			name = "";
		}
		List<String> lines = new ArrayList<>();
		for (int i = 1; i < rows.length; i++) {
			String row = SourceUtil.plain(rows[i]);
			if (!row.isEmpty()) {
				lines.add(row);
			}
		}
		return name.isEmpty() && lines.isEmpty() ? null : new EditItem(name.isEmpty() ? null : name, lines);
	}

	public static Map<String, Integer> names(Collection<Edit> edits) {
		Map<String, Integer> names = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
		for (Edit edit : edits) {
			if (edit.itemName() != null) {
				names.merge(edit.itemName(), 1, Integer::sum);
			}
		}
		return names;
	}

	public static List<Text> lines(EditItem item) {
		List<Text> lines = new ArrayList<>();
		if (item == null) {
			return lines;
		}
		if (item.name() != null) {
			lines.add(Text.literal(item.name(), Style.EMPTY.withColor(Formatting.AQUA)));
		}
		for (String line : item.lines()) {
			lines.add(Text.literal(line, Style.EMPTY.withColor(Formatting.GRAY)));
		}
		return lines;
	}

	public static Text tooltip(EditItem item) {
		List<Text> parts = new ArrayList<>();
		if (item.name() != null) {
			parts.add(Text.literal(item.name(), Style.EMPTY.withColor(Formatting.AQUA)));
		}
		for (String line : item.lines()) {
			parts.add(Text.literal((parts.isEmpty() ? "" : "\n") + line, Style.EMPTY.withColor(Formatting.GRAY)));
		}
		return Text.join(parts);
	}

	private static EditItem matched(HoverEvent hover, StringBuilder covered, String wanted, BlockId block) {
		if (hover == null || hover.action() != HoverAction.SHOW_TEXT || hover.text() == null) {
			return null;
		}
		if (!SourceUtil.plain(covered.toString()).toLowerCase(Locale.ROOT).equals(wanted)) {
			return null;
		}
		return parse(hover.text().plain(), block);
	}

	public static Edit traced(List<Edit> targets, String id, Supplier<List<Text>> tooltip) {
		String path = id.substring(id.indexOf(':') + 1);
		EditItem shown = null;
		for (Edit target : targets) {
			if (!target.block().path().equals(path)) {
				continue;
			}
			if (target.item() == null) {
				return target;
			}
			if (shown == null) {
				shown = item(tooltip.get());
			}
			if (matches(target.item(), shown)) {
				return target;
			}
		}
		return null;
	}

	public static String normal(String text) {
		if (text == null) {
			return "";
		}
		StringBuilder out = new StringBuilder();
		String plain = SourceUtil.plain(text).toLowerCase(Locale.ROOT);
		for (int i = 0; i < plain.length(); i++) {
			char c = plain.charAt(i);
			if (Character.isLetterOrDigit(c)) {
				out.append(c);
			}
		}
		return out.toString();
	}

	private static EditItem item(List<Text> tooltip) {
		List<String> lines = new ArrayList<>();
		for (int i = 1; i < tooltip.size(); i++) {
			lines.add(SourceUtil.plain(tooltip.get(i).plain()));
		}
		return new EditItem(tooltip.isEmpty() ? "" : SourceUtil.plain(tooltip.get(0).plain()), lines);
	}
}
