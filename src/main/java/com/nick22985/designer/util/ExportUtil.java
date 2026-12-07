package com.nick22985.designer.util;

import com.nick22985.designer.model.Design;
import com.nick22985.designer.model.Edition;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.model.PartKind;
import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.util.JsonUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class ExportUtil {
	private static final String DEFAULT_NAMESPACE = "custom";

	private ExportUtil() {
	}

	public static String dialogJson(Design design) {
		return JsonUtil.pretty(DialogJsonUtil.encode(design));
	}

	public static String dialogCommand(Design design) {
		return "/dialog show @s " + JsonUtil.write(DialogJsonUtil.encode(design));
	}

	public static String formJson(Design design) {
		return JsonUtil.pretty(FormJsonUtil.encode(design));
	}

	public static String namespace(String name) {
		String id = id(name);
		int split = id.indexOf(':');
		return split < 0 ? DEFAULT_NAMESPACE : id.substring(0, split);
	}

	public static String path(String name) {
		String id = id(name);
		int split = id.indexOf(':');
		return split < 0 ? id : id.substring(split + 1);
	}

	public static String id(String name) {
		String id = name.strip().toLowerCase(Locale.ROOT).replace(' ', '_').replaceAll("[^a-z0-9_.:/-]", "");
		return id.isEmpty() || id.startsWith(":") || id.endsWith(":") ? "my_dialog" : id;
	}

	public static String fileName(String name) {
		return id(name).replace(':', '.').replace('/', '.');
	}

	public static String cumulus(Design design) {
		Part root = design.form();
		StringBuilder out = new StringBuilder();
		switch (root.string("type")) {
			case "modal":
				out.append("ModalForm form = ModalForm.builder()\n");
				line(out, "title", quote(root.string("title")));
				line(out, "content", quote(root.string("content")));
				line(out, "button1", quote(root.string("button1")));
				line(out, "button2", quote(root.string("button2")));
				break;
			case "custom_form":
				out.append("CustomForm form = CustomForm.builder()\n");
				line(out, "title", quote(root.string("title")));
				for (Part part : design.formParts()) {
					element(out, part);
				}
				break;
			default:
				out.append("SimpleForm form = SimpleForm.builder()\n");
				line(out, "title", quote(root.string("title")));
				line(out, "content", quote(root.string("content")));
				for (Part part : design.formParts()) {
					if (part.kind() != PartKind.FORM_BUTTON) {
						continue;
					}
					if (part.is("image_type", "none")) {
						line(out, "button", quote(part.string("text")));
					} else {
						line(out, "button", quote(part.string("text")) + ", FormImage.Type." + part.string("image_type").toUpperCase(Locale.ROOT) + ", " + quote(part.string("image")));
					}
				}
				break;
		}
		out.append("\t.build();\n");
		return out.toString();
	}

	private static void element(StringBuilder out, Part part) {
		String text = quote(part.string("text"));
		switch (part.kind()) {
			case LABEL:
				line(out, "label", text);
				break;
			case INPUT:
				line(out, "input", text + ", " + quote(part.string("placeholder")) + ", " + quote(part.string("default")));
				break;
			case TOGGLE:
				line(out, "toggle", text + ", " + part.bool("default"));
				break;
			case DROPDOWN:
				line(out, "dropdown", text + ", " + list(part.string("options")) + ", " + part.integer("default"));
				break;
			case SLIDER:
				line(out, "slider", text + ", " + decimal(part.decimal("min")) + ", " + decimal(part.decimal("max")) + ", " + decimal(part.decimal("step")) + ", " + decimal(part.decimal("default")));
				break;
			case STEP_SLIDER:
				line(out, "stepSlider", text + ", " + list(part.string("steps")) + ", " + part.integer("default"));
				break;
			default:
				break;
		}
	}

	private static void line(StringBuilder out, String method, String args) {
		out.append("\t.").append(method).append('(').append(args).append(")\n");
	}

	private static String list(String lines) {
		List<String> quoted = new ArrayList<>();
		for (String line : PartFieldUtil.lines(lines)) {
			quoted.add(quote(line));
		}
		return "List.of(" + String.join(", ", quoted) + ")";
	}

	private static String quote(String value) {
		return JsonUtil.quote(value);
	}

	private static String decimal(double value) {
		return number(value) + "f";
	}

	public static String number(double value) {
		return value == Math.rint(value) && Math.abs(value) < 1e15 ? Long.toString((long) value) : Double.toString(value);
	}

	public static int parseInt(String value, int fallback) {
		try {
			return Integer.parseInt(value.strip());
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	public static Design read(String input, Design current) throws JsonException {
		String text = input.strip();
		int brace = text.indexOf('{');
		if (brace > 0 && !text.startsWith("{")) {
			text = text.substring(brace);
		}
		Map<String, Object> map = JsonUtil.parseObject(text);
		if (map.containsKey("edition") && map.containsKey("dialog")) {
			return PartJsonUtil.decode(map);
		}
		Design design = current.copy();
		if (FormJsonUtil.recognizes(map)) {
			design.edition(Edition.BEDROCK);
			return FormJsonUtil.decode(map, design);
		}
		if (!map.containsKey("type")) {
			throw new JsonException("Not a dialog or form", 0);
		}
		design.edition(Edition.JAVA);
		return DialogJsonUtil.decode(map, design);
	}
}
