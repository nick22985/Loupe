package com.nick22985.designer.export;

import com.nick22985.designer.glyph.Glyph;
import com.nick22985.designer.glyph.GlyphLibrary;
import com.nick22985.designer.util.JavaSourceUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PaperContext {
	private final boolean templated;
	private final GlyphLibrary library;
	private final Set<String> imports = new TreeSet<>();
	private final Set<String> warnings = new LinkedHashSet<>();
	private final List<String> constants = new ArrayList<>();
	private final Map<String, String> named = new HashMap<>();
	private final Set<String> constantNames = new HashSet<>();
	private final Set<String> locals = new HashSet<>();
	private final Set<String> textFonts = new TreeSet<>();
	private final Set<String> spaceFonts = new TreeSet<>();
	private final Set<Integer> characters = new TreeSet<>();
	private boolean escape;
	private boolean runtime;

	public PaperContext(boolean templated, GlyphLibrary library) {
		this.templated = templated;
		this.library = library;
		this.locals.addAll(List.of("data", "body", "inputs", "buttons", "base", "type", "builder"));
	}

	public boolean templated() {
		return this.templated;
	}

	public GlyphLibrary library() {
		return this.library;
	}

	public String use(String name) {
		this.imports.add(name);
		return name.substring(name.lastIndexOf('.') + 1);
	}

	public Set<String> imports() {
		return this.imports;
	}

	public void warn(String warning) {
		this.warnings.add(warning);
	}

	public List<String> warnings() {
		return new ArrayList<>(this.warnings);
	}

	public String constant(String type, String base, String value) {
		String key = type + "|" + value;
		String name = this.named.get(key);
		if (name == null) {
			name = JavaSourceUtil.unique(base, this.constantNames);
			this.named.put(key, name);
			this.constants.add("private static final " + type + " " + name + " = " + value + ";");
		}
		return name;
	}

	public String style(String value) {
		return this.constant(this.use("net.kyori.adventure.text.format.Style"), "STYLE_" + (this.countStyles() + 1), value);
	}

	private int countStyles() {
		int count = 0;
		for (String name : this.constantNames) {
			if (name.startsWith("STYLE_")) {
				count++;
			}
		}
		return count;
	}

	public String glyph(Glyph glyph) {
		if (glyph == null) {
			return "DialogGlyph.NONE";
		}
		this.spaceFonts.add(glyph.font());
		String value = "new DialogGlyph(" + JavaSourceUtil.quote(glyph.character()) + ", " + this.use("net.kyori.adventure.key.Key") + ".key(" + JavaSourceUtil.quote(glyph.font()) + "), " + this.library.advance(glyph) + ")";
		return this.constant("DialogGlyph", String.format(Locale.ROOT, "GLYPH_%04X", glyph.codepoint()), value);
	}

	public List<String> constants() {
		return this.constants;
	}

	public String local(String base) {
		return JavaSourceUtil.unique(base, this.locals);
	}

	public void escape() {
		this.escape = true;
	}

	public boolean escaped() {
		return this.escape;
	}

	public void runtime() {
		this.runtime = true;
	}

	public boolean usesRuntime() {
		return this.runtime;
	}

	public void textFont(String font) {
		this.textFonts.add(font == null ? GlyphLibrary.DEFAULT_FONT : font);
		this.spaceFonts.add(font == null ? GlyphLibrary.DEFAULT_FONT : font);
	}

	public Set<String> textFonts() {
		return this.textFonts;
	}

	public Set<String> spaceFonts() {
		return this.spaceFonts;
	}

	public void characters(String text) {
		if (text != null) {
			text.codePoints().forEach(this.characters::add);
		}
	}

	public Set<Integer> characters() {
		return this.characters;
	}
}
