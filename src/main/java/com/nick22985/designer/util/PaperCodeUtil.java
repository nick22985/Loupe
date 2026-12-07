package com.nick22985.designer.util;

import com.nick22985.designer.export.CodeScope;
import com.nick22985.designer.export.CodeWriter;
import com.nick22985.designer.export.DataModel;
import com.nick22985.designer.export.DataRecord;
import com.nick22985.designer.export.DataType;
import com.nick22985.designer.export.PaperContext;
import com.nick22985.designer.export.PaperDialogWriter;
import com.nick22985.designer.export.PaperExport;
import com.nick22985.designer.export.SourceFile;
import com.nick22985.designer.glyph.GlyphLibrary;
import com.nick22985.designer.model.Design;
import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.util.JsonUtil;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PaperCodeUtil {
	private static final List<String> RESERVED = List.of("Dialog", "DialogBase", "DialogType", "DialogBody", "DialogInput", "DialogAction", "ActionButton", "Component", "Style", "Key", "ClickEvent", "HoverEvent", "List", "ArrayList", "Objects", "UUID", "Bukkit", "ItemStack", "TextColor", "NamedTextColor", "ShadowColor", "TextDecoration", "RegistryAccess", "RegistryKey", "TypedKey", "TagKey", "RegistrySet", "BinaryTagHolder", "SingleOptionDialogInput", "TextDialogInput", "String", "Integer", "Long", "Double", "Float", "Boolean", "Object", "Map", "DialogGlyph", "DialogGlyphPiece", "DialogGlyphLayout", "DialogFontUtil");

	private PaperCodeUtil() {
	}

	public static PaperExport export(Design design, GlyphLibrary library) {
		String type = PaperCodeUtil.typeName(design.name());
		String className = type + "DialogUtil";
		Set<String> taken = new HashSet<>(RESERVED);
		taken.add(className);
		Map<?, ?> data = design.templated() ? PaperCodeUtil.data(design) : Map.of();
		PaperContext context = new PaperContext(design.templated(), library);
		DataModel model = design.templated() ? DataModelUtil.infer(data == null ? Map.of() : data, type + "Data", taken) : null;
		CodeScope scope = CodeScope.root("data", model == null ? null : DataType.of(model.root()));
		if (data == null) {
			context.warn("The sample data isn't valid JSON, so placeholders are left as written");
		}
		CodeWriter body = new PaperDialogWriter(context).create(design, scope);
		String dialog = context.use("io.papermc.paper.dialog.Dialog");
		CodeWriter out = new CodeWriter();
		for (String name : context.imports()) {
			out.line("import " + name + ";");
		}
		out.blank();
		out.open("public final class " + className);
		for (String constant : context.constants()) {
			out.line(constant);
		}
		if (!context.constants().isEmpty()) {
			out.blank();
		}
		out.open("private " + className + "()");
		out.close();
		out.blank();
		out.open("public static " + dialog + " create(" + (model == null ? "" : model.root().name() + " data") + ")");
		out.append(body);
		out.close();
		if (context.escaped()) {
			out.blank();
			out.open("private static String escape(String value)");
			out.line("return value.replace(\"\\\\\", \"\\\\\\\\\").replace(\"\\\"\", \"\\\\\\\"\");");
			out.close();
		}
		out.close();
		List<SourceFile> files = new ArrayList<>();
		files.add(new SourceFile(className + ".java", out.toString()));
		if (model != null) {
			for (DataRecord record : model.records()) {
				files.add(new SourceFile(record.name() + ".java", DataModelUtil.source(record, record == model.root(), data == null ? Map.of() : data)));
			}
		}
		if (context.usesRuntime()) {
			files.addAll(PaperRuntimeUtil.files(context));
		}
		return new PaperExport(files, context.warnings());
	}

	private static String typeName(String name) {
		String path = ExportUtil.path(name);
		String last = path.substring(path.lastIndexOf('/') + 1);
		String type = JavaSourceUtil.type(last);
		return Character.isDigit(type.charAt(0)) ? "Dialog" + type : type;
	}

	private static Map<?, ?> data(Design design) {
		try {
			Object parsed = JsonUtil.parse(design.data().string("json"), true);
			return parsed instanceof Map ? (Map<?, ?>) parsed : Map.of();
		} catch (JsonException e) {
			return null;
		}
	}
}
