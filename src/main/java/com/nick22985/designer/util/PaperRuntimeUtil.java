package com.nick22985.designer.util;

import com.nick22985.designer.export.PaperContext;
import com.nick22985.designer.export.SourceFile;
import com.nick22985.designer.glyph.Glyph;
import com.nick22985.designer.glyph.GlyphLibrary;
import com.nick22985.designer.glyph.SpaceSet;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PaperRuntimeUtil {
	private static final String ROOT = "designer/paper/";
	private static final int ROW = 32;

	private PaperRuntimeUtil() {
	}

	public static List<SourceFile> files(PaperContext context) {
		GlyphLibrary library = context.library();
		SpaceSet best = library.bestSpaces();
		String bestFont = best == null || best.isEmpty() ? GlyphLibrary.DEFAULT_FONT : best.font();
		List<String> tables = new ArrayList<>();
		for (String font : context.textFonts()) {
			PaperRuntimeUtil.widths(font, context.characters(), library, tables);
		}
		Set<String> fonts = new TreeSet<>(context.spaceFonts());
		fonts.add(bestFont);
		for (String font : fonts) {
			PaperRuntimeUtil.spaces(library.spaces(font), font, tables);
		}
		String fontUtil = PaperRuntimeUtil.read("DialogFontUtil")
			.replace("%BEST%", JavaSourceUtil.quote(bestFont))
			.replace("%LAYERED%", String.valueOf(best != null && best.negative()))
			.replace("%TABLES%", String.join("\n", tables));
		List<SourceFile> files = new ArrayList<>();
		files.add(new SourceFile("DialogGlyphLayout.java", PaperRuntimeUtil.read("DialogGlyphLayout")));
		files.add(new SourceFile("DialogGlyphPiece.java", PaperRuntimeUtil.read("DialogGlyphPiece")));
		files.add(new SourceFile("DialogGlyph.java", PaperRuntimeUtil.read("DialogGlyph")));
		files.add(new SourceFile("DialogFontUtil.java", fontUtil));
		return files;
	}

	private static void widths(String font, Set<Integer> characters, GlyphLibrary library, List<String> tables) {
		Set<Integer> codepoints = new TreeSet<>();
		for (int codepoint = 32; codepoint < 0x17F; codepoint++) {
			codepoints.add(codepoint);
		}
		codepoints.addAll(characters);
		if (!GlyphLibrary.DEFAULT_FONT.equals(font)) {
			for (Glyph glyph : library.bitmaps(font)) {
				codepoints.add(glyph.codepoint());
			}
		}
		codepoints.removeIf(Character::isISOControl);
		List<Integer> row = new ArrayList<>();
		for (int codepoint : codepoints) {
			row.add(codepoint);
			if (row.size() == ROW) {
				tables.add(PaperRuntimeUtil.widthLine(font, row, library));
				row.clear();
			}
		}
		if (!row.isEmpty()) {
			tables.add(PaperRuntimeUtil.widthLine(font, row, library));
		}
	}

	private static String widthLine(String font, List<Integer> row, GlyphLibrary library) {
		StringBuilder characters = new StringBuilder();
		List<String> widths = new ArrayList<>();
		Style style = GlyphLibrary.DEFAULT_FONT.equals(font) ? Style.EMPTY : Style.EMPTY.withFont(font);
		for (int codepoint : row) {
			String character = new String(Character.toChars(codepoint));
			characters.append(character);
			widths.add(String.valueOf(library.metrics().textWidth(Text.literal(character, style))));
		}
		return "\t\tDialogFontUtil.widths(" + JavaSourceUtil.quote(font) + ", " + JavaSourceUtil.quote(characters.toString()) + ", " + String.join(", ", widths) + ");";
	}

	private static void spaces(SpaceSet set, String font, List<String> tables) {
		if (set == null || set.isEmpty()) {
			return;
		}
		List<String> pairs = new ArrayList<>();
		for (Map.Entry<Integer, Integer> entry : set.advances().entrySet()) {
			pairs.add(entry.getKey() + ", " + String.format(Locale.ROOT, "0x%04X", entry.getValue()));
		}
		for (int from = 0; from < pairs.size(); from += ROW / 2) {
			List<String> chunk = pairs.subList(from, Math.min(pairs.size(), from + ROW / 2));
			tables.add("\t\tDialogFontUtil.spaces(" + JavaSourceUtil.quote(font) + ", " + String.join(", ", chunk) + ");");
		}
	}

	private static String read(String name) {
		try (InputStream in = PaperRuntimeUtil.class.getClassLoader().getResourceAsStream(ROOT + name + ".java.txt")) {
			if (in == null) {
				throw new IllegalStateException("Missing " + ROOT + name + ".java.txt");
			}
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
