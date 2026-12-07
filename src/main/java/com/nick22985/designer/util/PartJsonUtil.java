package com.nick22985.designer.util;

import com.nick22985.designer.model.Design;
import com.nick22985.designer.model.Edition;
import com.nick22985.designer.model.FieldSpec;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.model.PartKind;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.TextCodecUtil;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PartJsonUtil {
	private PartJsonUtil() {
	}

	public static Object convert(FieldSpec spec, Object value) {
		switch (spec.type()) {
			case TEXT:
				return TextCodecUtil.fromTree(value);
			case INT:
				return value instanceof Number ? (Object) ((Number) value).intValue() : null;
			case DECIMAL:
				return value instanceof Number ? (Object) ((Number) value).doubleValue() : null;
			case BOOL:
				return value instanceof Boolean ? value : null;
			case CHOICE:
				return spec.choices().contains(String.valueOf(value)) ? String.valueOf(value) : null;
			default:
				return value instanceof Map || value instanceof List ? null : String.valueOf(value);
		}
	}

	public static Map<String, Object> encode(Design design) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("name", design.name());
		map.put("edition", design.edition().name().toLowerCase(Locale.ROOT));
		map.put("dialog", part(design.dialog()));
		map.put("exit", part(design.exit()));
		map.put("dialog_parts", parts(design.dialogParts()));
		map.put("form", part(design.form()));
		map.put("form_parts", parts(design.formParts()));
		if (design.data().has("enabled") || design.data().has("json")) {
			map.put("data", part(design.data()));
		}
		return map;
	}

	public static Design decode(Map<String, Object> map) {
		Design design = new Design();
		design.name(String.valueOf(map.getOrDefault("name", "my_dialog")));
		design.edition("bedrock".equals(map.get("edition")) ? Edition.BEDROCK : Edition.JAVA);
		Part dialog = part(map.get("dialog"));
		if (dialog != null && dialog.kind() == PartKind.DIALOG) {
			design.dialog(dialog);
		}
		Part exit = part(map.get("exit"));
		if (exit != null && exit.kind() == PartKind.EXIT) {
			design.exit(exit);
		}
		Part form = part(map.get("form"));
		if (form != null && form.kind() == PartKind.FORM) {
			design.form(form);
		}
		Part data = part(map.get("data"));
		if (data != null && data.kind() == PartKind.DATA) {
			design.data(data);
		}
		addParts(map.get("dialog_parts"), design.dialogParts(), Edition.JAVA);
		addParts(map.get("form_parts"), design.formParts(), Edition.BEDROCK);
		return design;
	}

	private static void addParts(Object value, List<Part> into, Edition edition) {
		if (!(value instanceof List)) {
			return;
		}
		for (Object element : (List<?>) value) {
			Part part = part(element);
			if (part != null && part.kind().edition() == edition) {
				into.add(part);
			}
		}
	}

	private static List<Object> parts(List<Part> parts) {
		List<Object> list = new ArrayList<>();
		for (Part part : parts) {
			list.add(part(part));
		}
		return list;
	}

	private static Map<String, Object> part(Part part) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("kind", part.kind().key());
		for (FieldSpec spec : part.kind().fields()) {
			if (part.has(spec.key())) {
				Object value = part.get(spec.key());
				map.put(spec.key(), value instanceof Text ? DialogJsonUtil.tree((Text) value) : value);
			}
		}
		return map;
	}

	@SuppressWarnings("unchecked")
	private static Part part(Object value) {
		if (!(value instanceof Map)) {
			return null;
		}
		Map<String, Object> map = (Map<String, Object>) value;
		PartKind kind = null;
		for (PartKind candidate : PartKind.values()) {
			if (candidate.key().equals(map.get("kind"))) {
				kind = candidate;
			}
		}
		if (kind == null) {
			return null;
		}
		Part part = new Part(kind);
		for (FieldSpec spec : kind.fields()) {
			if (map.containsKey(spec.key())) {
				part.set(spec.key(), convert(spec, map.get(spec.key())));
			}
		}
		return part;
	}
}
