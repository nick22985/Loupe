package com.nick22985.designer.util;

import com.nick22985.designer.model.Design;
import com.nick22985.designer.model.FieldSpec;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.model.PartGroup;
import com.nick22985.designer.model.PartKind;
import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextDialect;
import com.nick22985.lib.util.JsonUtil;
import com.nick22985.lib.util.TextCodecUtil;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class DialogJsonUtil {
	private static final String MINECRAFT = "minecraft:";

	private DialogJsonUtil() {
	}

	public static Map<String, Object> encode(Design design) {
		Part root = design.dialog();
		String type = root.string("type");
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("type", MINECRAFT + type);
		map.put("title", tree(root.text("title")));
		if (!root.text("external_title").isEmpty()) {
			map.put("external_title", tree(root.text("external_title")));
		}
		List<Object> body = new ArrayList<>();
		for (Part part : design.parts(PartGroup.BODY)) {
			body.add(body(part));
		}
		if (!body.isEmpty()) {
			map.put("body", body);
		}
		List<Object> inputs = new ArrayList<>();
		for (Part part : design.parts(PartGroup.INPUT)) {
			inputs.add(input(part));
		}
		if (!inputs.isEmpty()) {
			map.put("inputs", inputs);
		}
		optional(map, "can_close_with_escape", root, "can_close_with_escape");
		optional(map, "pause", root, "pause");
		optional(map, "after_action", root, "after_action");
		List<Part> buttons = design.parts(PartGroup.BUTTON);
		switch (type) {
			case "notice":
				if (!buttons.isEmpty()) {
					map.put("action", button(buttons.get(0)));
				}
				break;
			case "confirmation":
				map.put("yes", button(buttons.isEmpty() ? new Part(PartKind.BUTTON).set("label", Text.translatable("gui.yes")) : buttons.get(0)));
				map.put("no", button(buttons.size() < 2 ? new Part(PartKind.BUTTON).set("label", Text.translatable("gui.no")).set("action", "none") : buttons.get(1)));
				break;
			case "multi_action":
				List<Object> actions = new ArrayList<>();
				for (Part button : buttons) {
					actions.add(button(button));
				}
				if (actions.isEmpty()) {
					actions.add(button(new Part(PartKind.BUTTON)));
				}
				map.put("actions", actions);
				listFields(map, design, false);
				break;
			case "server_links":
				listFields(map, design, true);
				break;
			case "dialog_list":
				map.put("dialogs", dialogs(root.string("dialogs")));
				listFields(map, design, true);
				break;
			default:
				break;
		}
		return map;
	}

	private static void listFields(Map<String, Object> map, Design design, boolean buttonWidth) {
		if (design.usesExit()) {
			map.put("exit_action", button(design.exit()));
		}
		optional(map, "columns", design.dialog(), "columns");
		if (buttonWidth) {
			optional(map, "button_width", design.dialog(), "button_width");
		}
	}

	private static Object dialogs(String value) {
		List<String> ids = new ArrayList<>();
		for (String id : value.split("[,\\s]+")) {
			if (!id.isEmpty()) {
				ids.add(id);
			}
		}
		return ids.size() == 1 ? ids.get(0) : ids;
	}

	private static Map<String, Object> body(Part part) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("type", part.kind().id());
		if (part.kind() == PartKind.MESSAGE) {
			map.put("contents", tree(part.text("contents")));
			optional(map, "width", part, "width");
			return map;
		}
		Map<String, Object> item = new LinkedHashMap<>();
		item.put("id", part.string("item"));
		if (part.integer("count") != 1) {
			item.put("count", part.integer("count"));
		}
		if (!part.string("components").isBlank()) {
			item.put("components", json(part.string("components")));
		}
		map.put("item", item);
		if (!part.text("description").isEmpty()) {
			Map<String, Object> description = new LinkedHashMap<>();
			description.put("contents", tree(part.text("description")));
			optional(description, "width", part, "description_width");
			map.put("description", description);
		}
		optional(map, "show_decorations", part, "show_decorations");
		optional(map, "show_tooltip", part, "show_tooltip");
		optional(map, "width", part, "width");
		optional(map, "height", part, "height");
		return map;
	}

	private static Map<String, Object> input(Part part) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("type", part.kind().id());
		map.put("key", part.string("key"));
		map.put("label", tree(part.text("label")));
		switch (part.kind()) {
			case TEXT_INPUT:
				optional(map, "label_visible", part, "label_visible");
				optional(map, "width", part, "width");
				optional(map, "initial", part, "initial");
				optional(map, "max_length", part, "max_length");
				if (part.bool("multiline")) {
					Map<String, Object> multiline = new LinkedHashMap<>();
					if (part.integer("max_lines") > 0) {
						multiline.put("max_lines", part.integer("max_lines"));
					}
					if (part.integer("height") > 0) {
						multiline.put("height", part.integer("height"));
					}
					map.put("multiline", multiline);
				}
				break;
			case BOOLEAN_INPUT:
				optional(map, "initial", part, "initial");
				optional(map, "on_true", part, "on_true");
				optional(map, "on_false", part, "on_false");
				break;
			case OPTION_INPUT:
				optional(map, "label_visible", part, "label_visible");
				optional(map, "width", part, "width");
				List<Object> options = new ArrayList<>();
				String initial = part.string("initial");
				for (String line : PartFieldUtil.lines(part.string("options"))) {
					Map<String, Object> option = new LinkedHashMap<>();
					String id = PartFieldUtil.optionId(line);
					option.put("id", id);
					String display = PartFieldUtil.optionDisplay(line);
					if (display != null) {
						option.put("display", tree(PartFieldUtil.optionText(display)));
					}
					if (id.equals(initial)) {
						option.put("initial", true);
					}
					options.add(option);
				}
				map.put("options", options);
				break;
			case RANGE_INPUT:
				optional(map, "label_format", part, "label_format");
				optional(map, "width", part, "width");
				map.put("start", part.decimal("start"));
				map.put("end", part.decimal("end"));
				if (part.decimal("step") > 0) {
					map.put("step", part.decimal("step"));
				}
				try {
					if (!part.string("initial").isBlank()) {
						map.put("initial", Double.parseDouble(part.string("initial").strip()));
					}
				} catch (NumberFormatException ignored) {
				}
				break;
			default:
				break;
		}
		return map;
	}

	private static Map<String, Object> button(Part part) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("label", tree(part.text("label")));
		if (!part.text("tooltip").isEmpty()) {
			map.put("tooltip", tree(part.text("tooltip")));
		}
		optional(map, "width", part, "width");
		String type = part.string("action");
		if ("none".equals(type)) {
			return map;
		}
		Map<String, Object> action = new LinkedHashMap<>();
		action.put("type", type);
		String value = part.string("value");
		switch (type) {
			case "run_command":
			case "suggest_command":
				action.put("command", value);
				break;
			case "open_url":
				action.put("url", value);
				break;
			case "copy_to_clipboard":
				action.put("value", value);
				break;
			case "change_page":
				action.put("page", ExportUtil.parseInt(value, 1));
				break;
			case "show_dialog":
				action.put("dialog", value.startsWith("{") ? json(value) : value);
				break;
			case "custom":
				action.put("id", value);
				if (!part.string("payload").isBlank()) {
					action.put("payload", json(part.string("payload")));
				}
				break;
			case "dynamic/run_command":
				action.put("template", value);
				break;
			case "dynamic/custom":
				action.put("id", value);
				if (!part.string("payload").isBlank()) {
					action.put("additions", json(part.string("payload")));
				}
				break;
			default:
				break;
		}
		map.put("action", action);
		return map;
	}

	private static void optional(Map<String, Object> map, String jsonKey, Part part, String key) {
		FieldSpec spec = part.kind().field(key);
		Object value = part.get(key);
		if (value != null && (spec == null || !Objects.equals(value, spec.fallback()))) {
			map.put(jsonKey, value);
		}
	}

	private static Object json(String value) {
		try {
			return JsonUtil.parse(value, true);
		} catch (JsonException e) {
			return value;
		}
	}

	public static Object tree(Text text) {
		try {
			return JsonUtil.parse(TextCodecUtil.toJson(text, TextDialect.NBT));
		} catch (JsonException e) {
			return text.plain();
		}
	}

	public static Design decode(Map<String, Object> map, Design into) {
		Part root = new Part(PartKind.DIALOG);
		String type = strip(string(map.get("type"), "notice"));
		if (!PartFieldUtil.DIALOG_TYPES.contains(type)) {
			type = "notice";
		}
		root.set("type", type);
		root.set("title", TextCodecUtil.fromTree(map.getOrDefault("title", "")));
		if (map.containsKey("external_title")) {
			root.set("external_title", TextCodecUtil.fromTree(map.get("external_title")));
		}
		copy(map, "can_close_with_escape", root, "can_close_with_escape");
		copy(map, "pause", root, "pause");
		copy(map, "after_action", root, "after_action");
		copy(map, "columns", root, "columns");
		copy(map, "button_width", root, "button_width");
		Object dialogs = map.get("dialogs");
		if (dialogs instanceof List) {
			List<String> ids = new ArrayList<>();
			for (Object id : (List<?>) dialogs) {
				ids.add(String.valueOf(id));
			}
			root.set("dialogs", String.join(", ", ids));
		} else if (dialogs instanceof String) {
			root.set("dialogs", dialogs);
		}
		root.set("has_exit", map.containsKey("exit_action"));
		List<Part> parts = into.dialogParts();
		parts.clear();
		for (Map<String, Object> element : objects(map.get("body"))) {
			Part part = decodeBody(element);
			if (part != null) {
				parts.add(part);
			}
		}
		for (Map<String, Object> element : objects(map.get("inputs"))) {
			Part part = decodeInput(element);
			if (part != null) {
				parts.add(part);
			}
		}
		List<Map<String, Object>> buttons = new ArrayList<>();
		if (map.get("action") instanceof Map) {
			buttons.add(object(map.get("action")));
		}
		if (map.get("yes") instanceof Map) {
			buttons.add(object(map.get("yes")));
		}
		if (map.get("no") instanceof Map) {
			buttons.add(object(map.get("no")));
		}
		buttons.addAll(objects(map.get("actions")));
		for (Map<String, Object> button : buttons) {
			parts.add(decodeButton(button, PartKind.BUTTON));
		}
		into.exit(map.get("exit_action") instanceof Map ? decodeButton(object(map.get("exit_action")), PartKind.EXIT) : new Part(PartKind.EXIT));
		into.dialog(root);
		return into;
	}

	private static Part decodeBody(Map<String, Object> map) {
		String type = strip(string(map.get("type"), ""));
		if ("plain_message".equals(type)) {
			Part part = new Part(PartKind.MESSAGE);
			part.set("contents", TextCodecUtil.fromTree(map.getOrDefault("contents", "")));
			copy(map, "width", part, "width");
			return part;
		}
		if (!"item".equals(type)) {
			return null;
		}
		Part part = new Part(PartKind.ITEM);
		Object item = map.get("item");
		if (item instanceof String) {
			part.set("item", item);
		} else if (item instanceof Map) {
			Map<String, Object> stack = object(item);
			part.set("item", string(stack.get("id"), "minecraft:stone"));
			copy(stack, "count", part, "count");
			if (stack.get("components") instanceof Map) {
				part.set("components", JsonUtil.write(stack.get("components")));
			}
		}
		Object description = map.get("description");
		if (description instanceof Map) {
			Map<String, Object> described = object(description);
			part.set("description", TextCodecUtil.fromTree(described.getOrDefault("contents", "")));
			copy(described, "width", part, "description_width");
		} else if (description != null) {
			part.set("description", TextCodecUtil.fromTree(description));
		}
		copy(map, "show_decorations", part, "show_decorations");
		copy(map, "show_tooltip", part, "show_tooltip");
		copy(map, "width", part, "width");
		copy(map, "height", part, "height");
		return part;
	}

	private static Part decodeInput(Map<String, Object> map) {
		String type = strip(string(map.get("type"), ""));
		PartKind kind;
		switch (type) {
			case "text":
				kind = PartKind.TEXT_INPUT;
				break;
			case "boolean":
				kind = PartKind.BOOLEAN_INPUT;
				break;
			case "single_option":
				kind = PartKind.OPTION_INPUT;
				break;
			case "number_range":
				kind = PartKind.RANGE_INPUT;
				break;
			default:
				return null;
		}
		Part part = new Part(kind);
		copy(map, "key", part, "key");
		part.set("label", TextCodecUtil.fromTree(map.getOrDefault("label", "")));
		for (String key : List.of("label_visible", "width", "initial", "max_length", "on_true", "on_false", "label_format", "start", "end", "step")) {
			copy(map, key, part, key);
		}
		if (kind == PartKind.TEXT_INPUT && map.get("multiline") instanceof Map) {
			Map<String, Object> multiline = object(map.get("multiline"));
			part.set("multiline", true);
			copy(multiline, "max_lines", part, "max_lines");
			copy(multiline, "height", part, "height");
		}
		if (kind == PartKind.RANGE_INPUT && !map.containsKey("step")) {
			part.set("step", 0.0);
		}
		if (kind == PartKind.RANGE_INPUT && map.get("initial") instanceof Number) {
			part.set("initial", ExportUtil.number(((Number) map.get("initial")).doubleValue()));
		}
		if (kind == PartKind.OPTION_INPUT) {
			List<String> lines = new ArrayList<>();
			part.set("initial", null);
			for (Object entry : map.get("options") instanceof List ? (List<?>) map.get("options") : List.of()) {
				if (entry instanceof String) {
					lines.add((String) entry);
					continue;
				}
				if (!(entry instanceof Map)) {
					continue;
				}
				Map<String, Object> option = object(entry);
				String id = string(option.get("id"), "");
				lines.add(option.containsKey("display") ? id + "=" + PartFieldUtil.optionString(TextCodecUtil.fromTree(option.get("display"))) : id);
				if (Boolean.TRUE.equals(option.get("initial"))) {
					part.set("initial", id);
				}
			}
			part.set("options", String.join("\n", lines));
		}
		return part;
	}

	private static Part decodeButton(Map<String, Object> map, PartKind kind) {
		Part part = new Part(kind);
		part.set("label", TextCodecUtil.fromTree(map.getOrDefault("label", "")));
		if (map.containsKey("tooltip")) {
			part.set("tooltip", TextCodecUtil.fromTree(map.get("tooltip")));
		}
		copy(map, "width", part, "width");
		if (!(map.get("action") instanceof Map)) {
			part.set("action", "none");
			return part;
		}
		Map<String, Object> action = object(map.get("action"));
		String type = strip(string(action.get("type"), "none"));
		if (!PartFieldUtil.ACTIONS.contains(type)) {
			type = "none";
		}
		part.set("action", type);
		for (String key : List.of("command", "url", "value", "page", "dialog", "id", "template")) {
			if (action.containsKey(key)) {
				Object value = action.get(key);
				part.set("value", value instanceof Map || value instanceof List ? JsonUtil.write(value) : String.valueOf(value));
				break;
			}
		}
		Object payload = action.containsKey("payload") ? action.get("payload") : action.get("additions");
		if (payload != null) {
			part.set("payload", payload instanceof String ? (String) payload : JsonUtil.write(payload));
		}
		return part;
	}

	private static void copy(Map<String, Object> map, String jsonKey, Part part, String key) {
		Object value = map.get(jsonKey);
		FieldSpec spec = part.kind().field(key);
		if (value == null || spec == null) {
			return;
		}
		Object converted = PartJsonUtil.convert(spec, value);
		if (converted != null) {
			part.set(key, converted);
		}
	}

	private static String strip(String type) {
		return type.startsWith(MINECRAFT) ? type.substring(MINECRAFT.length()) : type;
	}

	private static String string(Object value, String fallback) {
		return value == null ? fallback : String.valueOf(value);
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> object(Object value) {
		return (Map<String, Object>) value;
	}

	private static List<Map<String, Object>> objects(Object value) {
		List<Map<String, Object>> objects = new ArrayList<>();
		if (value instanceof Map) {
			objects.add(object(value));
		} else if (value instanceof List) {
			for (Object element : (List<?>) value) {
				if (element instanceof Map) {
					objects.add(object(element));
				}
			}
		}
		return objects;
	}
}
