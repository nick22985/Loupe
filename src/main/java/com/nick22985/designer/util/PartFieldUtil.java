package com.nick22985.designer.util;

import com.nick22985.designer.model.FieldSpec;
import com.nick22985.designer.model.FieldType;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.model.PartGroup;
import com.nick22985.designer.model.PartKind;
import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.JsonUtil;
import com.nick22985.lib.util.LegacyTextUtil;
import com.nick22985.lib.util.TextCodecUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PartFieldUtil {
	public static final List<String> DIALOG_TYPES = List.of("notice", "confirmation", "multi_action", "server_links", "dialog_list");
	public static final List<String> AFTER_ACTIONS = List.of("close", "none", "wait_for_response");
	public static final List<String> ACTIONS = List.of("none", "run_command", "suggest_command", "open_url", "copy_to_clipboard", "change_page", "show_dialog", "custom", "dynamic/run_command", "dynamic/custom");
	public static final List<String> FORM_TYPES = List.of("form", "modal", "custom_form");
	public static final List<String> IMAGE_TYPES = List.of("none", "path", "url");
	public static final List<String> TEMPLATE_KEYS = List.of("repeat", "as", "show_if");

	private PartFieldUtil() {
	}

	public static List<FieldSpec> button(String label, String action, String value) {
		return List.of(
			FieldSpec.of("label", FieldType.TEXT, Text.literal(label)),
			FieldSpec.of("tooltip", FieldType.TEXT, Text.EMPTY),
			FieldSpec.of("width", FieldType.INT, 150),
			FieldSpec.choice("action", action, ACTIONS),
			FieldSpec.of("value", FieldType.STRING, value).when(part -> !part.is("action", "none")),
			FieldSpec.of("payload", FieldType.STRING, "").when(part -> part.is("action", "custom") || part.is("action", "dynamic/custom")),
			FieldSpec.of("layout", FieldType.STRING, "").when(part -> false)
		);
	}

	public static List<FieldSpec> templated(PartGroup group, List<FieldSpec> fields) {
		if (group == PartGroup.ROOT || group == PartGroup.EXIT || group == PartGroup.DATA) {
			return fields;
		}
		List<FieldSpec> all = new ArrayList<>(fields);
		all.add(FieldSpec.of("repeat", FieldType.STRING, "").structural());
		all.add(FieldSpec.of("as", FieldType.STRING, "item").when(part -> !part.string("repeat").isBlank()));
		all.add(FieldSpec.of("show_if", FieldType.STRING, ""));
		return List.copyOf(all);
	}

	public static boolean listType(String type) {
		return "multi_action".equals(type) || "server_links".equals(type) || "dialog_list".equals(type);
	}

	public static List<PartKind> addable(Part root) {
		List<PartKind> kinds = new ArrayList<>();
		if (root.kind() == PartKind.DIALOG) {
			kinds.addAll(List.of(PartKind.MESSAGE, PartKind.ITEM, PartKind.TEXT_INPUT, PartKind.BOOLEAN_INPUT, PartKind.OPTION_INPUT, PartKind.RANGE_INPUT));
			if (root.is("type", "notice") || root.is("type", "confirmation") || root.is("type", "multi_action")) {
				kinds.add(PartKind.BUTTON);
			}
		} else if (root.is("type", "form")) {
			kinds.add(PartKind.FORM_BUTTON);
		} else if (root.is("type", "custom_form")) {
			kinds.addAll(List.of(PartKind.LABEL, PartKind.INPUT, PartKind.TOGGLE, PartKind.DROPDOWN, PartKind.SLIDER, PartKind.STEP_SLIDER));
		}
		return kinds;
	}

	public static String readable(String value) {
		StringBuilder out = new StringBuilder();
		value.codePoints().forEach(point -> {
			if (Character.getType(point) == Character.PRIVATE_USE) {
				return;
			}
			out.appendCodePoint(Character.isWhitespace(point) ? ' ' : point);
		});
		return out.toString().replaceAll(" {2,}", " ").strip();
	}

	public static List<String> lines(String value) {
		List<String> lines = new ArrayList<>();
		for (String line : value.split("\n")) {
			if (!line.isBlank()) {
				lines.add(line.strip());
			}
		}
		return lines;
	}

	public static String optionId(String line) {
		int split = line.indexOf('=');
		return split < 0 ? line : line.substring(0, split).strip();
	}

	public static String optionDisplay(String line) {
		int split = line.indexOf('=');
		return split < 0 ? null : line.substring(split + 1).strip();
	}

	public static Text optionText(String display) {
		if (display.startsWith("{") || display.startsWith("[")) {
			try {
				return TextCodecUtil.fromTree(JsonUtil.parse(display));
			} catch (JsonException ignored) {
			}
		}
		return LegacyTextUtil.parse(display);
	}

	public static String optionString(Text text) {
		String legacy = LegacyTextUtil.toLegacy(text);
		Object tree = DialogJsonUtil.tree(text);
		return Objects.equals(DialogJsonUtil.tree(LegacyTextUtil.parse(legacy)), tree) ? legacy : JsonUtil.write(tree);
	}
}
