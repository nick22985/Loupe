package com.nick22985.designer.template;

import com.nick22985.designer.glyph.Composed;
import com.nick22985.designer.glyph.GlyphComposeUtil;
import com.nick22985.designer.glyph.GlyphLibrary;
import com.nick22985.designer.glyph.Layout;
import com.nick22985.designer.glyph.LayoutJsonUtil;
import com.nick22985.designer.model.Design;
import com.nick22985.designer.model.FieldSpec;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.model.PartKind;
import com.nick22985.designer.util.PartFieldUtil;
import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.text.Text;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class TemplateRenderUtil {
	private TemplateRenderUtil() {
	}

	public static Rendered render(Design design, GlyphLibrary library) {
		if (!design.templated()) {
			return new Rendered(design, new IdentityHashMap<>());
		}
		Scope scope;
		try {
			scope = TemplateUtil.data(design.data().string("json"));
		} catch (JsonException e) {
			scope = Scope.EMPTY;
		}
		return TemplateRenderUtil.render(design, scope, library);
	}

	public static Rendered render(Design design, Scope scope, GlyphLibrary library) {
		Map<Part, Part> origins = new IdentityHashMap<>();
		Design out = design.copy();
		out.dialog(TemplateRenderUtil.part(design.dialog(), scope, library, origins));
		out.exit(TemplateRenderUtil.part(design.exit(), scope, library, origins));
		out.form(TemplateRenderUtil.part(design.form(), scope, library, origins));
		TemplateRenderUtil.parts(design.dialogParts(), out.dialogParts(), scope, library, origins);
		TemplateRenderUtil.parts(design.formParts(), out.formParts(), scope, library, origins);
		return new Rendered(out, origins);
	}

	private static void parts(List<Part> parts, List<Part> into, Scope scope, GlyphLibrary library, Map<Part, Part> origins) {
		into.clear();
		for (Part part : parts) {
			List<Scope> scopes = part.has("repeat") ? TemplateUtil.each(part.string("repeat"), part.string("as"), scope) : List.of(scope);
			for (Scope each : scopes) {
				if (TemplateUtil.test(part.string("show_if"), each)) {
					into.add(TemplateRenderUtil.part(part, each, library, origins));
				}
			}
		}
	}

	private static Part part(Part part, Scope scope, GlyphLibrary library, Map<Part, Part> origins) {
		Part out = part.copy();
		origins.put(out, part);
		for (String key : PartFieldUtil.TEMPLATE_KEYS) {
			out.set(key, null);
		}
		String composed = TemplateRenderUtil.layout(part, out, scope, library);
		for (FieldSpec spec : part.kind().fields()) {
			if (spec.key().equals("layout") || spec.key().equals(composed) || PartFieldUtil.TEMPLATE_KEYS.contains(spec.key())) {
				continue;
			}
			Object value = part.get(spec.key());
			Object filled = value;
			if (value instanceof Text) {
				filled = TemplateUtil.fill((Text) value, scope);
			} else if (value instanceof String) {
				filled = TemplateUtil.fill((String) value, scope);
			}
			if (filled != value && !filled.equals(value)) {
				out.set(spec.key(), filled);
			}
		}
		return out;
	}

	private static String layout(Part part, Part out, Scope scope, GlyphLibrary library) {
		if (library == null || part.string("layout").isEmpty()) {
			return null;
		}
		String key = part.kind() == PartKind.MESSAGE ? "contents" : "label";
		Layout layout = LayoutJsonUtil.read(part.string("layout"), library);
		if (layout.pieces().isEmpty() || !GlyphComposeUtil.same(GlyphComposeUtil.write(layout.pieces(), library, layout.frame()).text(), part.text(key))) {
			return null;
		}
		Layout filled = TemplateLayoutUtil.fill(layout, scope, library);
		Composed composed = GlyphComposeUtil.write(filled.pieces(), library, filled.frame());
		out.set(key, composed.text());
		if (part.kind() == PartKind.MESSAGE) {
			out.set("width", composed.width());
		}
		out.set("layout", null);
		return key;
	}

	public static List<Part> sources(Rendered rendered, Part origin) {
		List<Part> parts = new ArrayList<>();
		for (Map.Entry<Part, Part> entry : rendered.origins().entrySet()) {
			if (entry.getValue() == origin) {
				parts.add(entry.getKey());
			}
		}
		return parts;
	}
}
