package com.nick22985.designer.util;

import com.nick22985.designer.model.Design;
import com.nick22985.designer.model.FieldSpec;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.model.PartKind;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class FormJsonUtil {
	private FormJsonUtil() {
	}

	public static Map<String, Object> encode(Design design) {
		Part root = design.form();
		String type = root.string("type");
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("type", type);
		map.put("title", root.string("title"));
		switch (type) {
			case "modal":
				map.put("content", root.string("content"));
				map.put("button1", root.string("button1"));
				map.put("button2", root.string("button2"));
				break;
			case "custom_form":
				List<Object> content = new ArrayList<>();
				for (Part part : design.formParts()) {
					if (part.kind() != PartKind.FORM_BUTTON) {
						content.add(element(part));
					}
				}
				map.put("content", content);
				break;
			default:
				map.put("content", root.string("content"));
				List<Object> buttons = new ArrayList<>();
				for (Part part : design.formParts()) {
					if (part.kind() == PartKind.FORM_BUTTON) {
						buttons.add(button(part));
					}
				}
				map.put("buttons", buttons);
				break;
		}
		return map;
	}

	private static Map<String, Object> button(Part part) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("text", part.string("text"));
		if (!part.is("image_type", "none")) {
			Map<String, Object> image = new LinkedHashMap<>();
			image.put("type", part.string("image_type"));
			image.put("data", part.string("image"));
			map.put("image", image);
		}
		return map;
	}

	private static Map<String, Object> element(Part part) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("type", part.kind().id());
		map.put("text", part.string("text"));
		switch (part.kind()) {
			case INPUT:
				map.put("placeholder", part.string("placeholder"));
				map.put("default", part.string("default"));
				break;
			case TOGGLE:
				map.put("default", part.bool("default"));
				break;
			case DROPDOWN:
				map.put("options", PartFieldUtil.lines(part.string("options")));
				map.put("default", part.integer("default"));
				break;
			case SLIDER:
				map.put("min", part.decimal("min"));
				map.put("max", part.decimal("max"));
				map.put("step", part.decimal("step"));
				map.put("default", part.decimal("default"));
				break;
			case STEP_SLIDER:
				map.put("steps", PartFieldUtil.lines(part.string("steps")));
				map.put("default", part.integer("default"));
				break;
			default:
				break;
		}
		return map;
	}

	public static boolean recognizes(Map<String, Object> map) {
		Object type = map.get("type");
		return PartFieldUtil.FORM_TYPES.contains(type) && !(map.get("title") instanceof Map);
	}

	public static Design decode(Map<String, Object> map, Design into) {
		Part root = new Part(PartKind.FORM);
		String type = String.valueOf(map.get("type"));
		root.set("type", PartFieldUtil.FORM_TYPES.contains(type) ? type : "form");
		root.set("title", String.valueOf(map.getOrDefault("title", "")));
		if (map.get("content") instanceof String) {
			root.set("content", map.get("content"));
		}
		if (map.containsKey("button1")) {
			root.set("button1", String.valueOf(map.get("button1")));
		}
		if (map.containsKey("button2")) {
			root.set("button2", String.valueOf(map.get("button2")));
		}
		List<Part> parts = into.formParts();
		parts.clear();
		for (Map<String, Object> button : objects(map.get("buttons"))) {
			Part part = new Part(PartKind.FORM_BUTTON);
			part.set("text", String.valueOf(button.getOrDefault("text", "")));
			Object image = button.get("image");
			if (image instanceof Map) {
				Map<String, Object> data = object(image);
				part.set("image_type", "url".equals(data.get("type")) ? "url" : "path");
				part.set("image", String.valueOf(data.getOrDefault("data", "")));
			}
			parts.add(part);
		}
		for (Map<String, Object> element : objects(map.get("content"))) {
			Part part = element(element);
			if (part != null) {
				parts.add(part);
			}
		}
		into.form(root);
		return into;
	}

	private static Part element(Map<String, Object> map) {
		PartKind kind = null;
		for (PartKind candidate : List.of(PartKind.LABEL, PartKind.INPUT, PartKind.TOGGLE, PartKind.DROPDOWN, PartKind.SLIDER, PartKind.STEP_SLIDER)) {
			if (candidate.id().equals(map.get("type"))) {
				kind = candidate;
			}
		}
		if (kind == null) {
			return null;
		}
		Part part = new Part(kind);
		for (String key : List.of("text", "placeholder", "default", "min", "max", "step")) {
			FieldSpec spec = kind.field(key);
			if (spec != null && map.containsKey(key)) {
				part.set(key, PartJsonUtil.convert(spec, map.get(key)));
			}
		}
		if (map.get("options") instanceof List) {
			part.set("options", lines(map.get("options")));
		}
		if (map.get("steps") instanceof List) {
			part.set("steps", lines(map.get("steps")));
		}
		return part;
	}

	private static String lines(Object value) {
		List<String> lines = new ArrayList<>();
		for (Object line : (List<?>) value) {
			lines.add(String.valueOf(line));
		}
		return String.join("\n", lines);
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> object(Object value) {
		return (Map<String, Object>) value;
	}

	private static List<Map<String, Object>> objects(Object value) {
		List<Map<String, Object>> objects = new ArrayList<>();
		if (value instanceof List) {
			for (Object element : (List<?>) value) {
				if (element instanceof Map) {
					objects.add(object(element));
				}
			}
		}
		return objects;
	}
}
