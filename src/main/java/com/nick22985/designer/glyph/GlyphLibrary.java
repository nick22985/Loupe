package com.nick22985.designer.glyph;

import com.nick22985.lib.platform.ResourceService;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.TextMetrics;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class GlyphLibrary {
	public static final String DEFAULT_FONT = "minecraft:default";
	private static final Set<String> VANILLA = Set.of("minecraft:font/ascii.png", "minecraft:font/accented.png", "minecraft:font/nonlatin_european.png", "minecraft:font/ascii_sga.png", "minecraft:font/asciillager.png");
	private final ResourceService resources;
	private final TextMetrics metrics;
	private final Map<String, Map<Integer, Glyph>> fonts = new TreeMap<>();
	private final Map<String, List<Glyph>> variants = new HashMap<>();
	private final Map<String, SpaceSet> spaces = new HashMap<>();
	private final Map<Glyph, Integer> advances = new HashMap<>();
	private SpaceSet bestSpaces;

	private GlyphLibrary(ResourceService resources, TextMetrics metrics) {
		this.resources = resources;
		this.metrics = metrics;
	}

	public static GlyphLibrary load(ResourceService resources, TextMetrics metrics) {
		GlyphLibrary library = new GlyphLibrary(resources, metrics);
		for (String resource : resources.list("font")) {
			String font = FontJsonUtil.fontId(resource);
			library.resolve(font, new HashSet<>());
		}
		library.index();
		return library;
	}

	private Map<Integer, Glyph> resolve(String font, Set<String> visiting) {
		Map<Integer, Glyph> known = this.fonts.get(font);
		if (known != null) {
			return known;
		}
		if (!visiting.add(font)) {
			return Map.of();
		}
		Map<Integer, Glyph> glyphs = new LinkedHashMap<>();
		for (String json : this.resources.readAll(FontJsonUtil.resource(font))) {
			for (FontSource source : FontJsonUtil.parse(json)) {
				this.add(font, source, glyphs, visiting);
			}
		}
		visiting.remove(font);
		this.fonts.put(font, glyphs);
		return glyphs;
	}

	private void add(String font, FontSource source, Map<Integer, Glyph> glyphs, Set<String> visiting) {
		switch (source.type()) {
			case "bitmap":
				for (int row = 0; row < source.rows().size(); row++) {
					int[] codepoints = source.rows().get(row);
					for (int column = 0; column < codepoints.length; column++) {
						int codepoint = codepoints[column];
						if (codepoint != 0 && codepoint != ' ') {
							glyphs.putIfAbsent(codepoint, Glyph.bitmap(font, codepoint, source.ascent(), source.height(), source.file(), row, column));
						}
					}
				}
				break;
			case "space":
				for (Map.Entry<Integer, Integer> entry : source.advances().entrySet()) {
					glyphs.putIfAbsent(entry.getKey(), Glyph.space(font, entry.getKey(), entry.getValue()));
				}
				break;
			case "reference":
				for (Glyph glyph : this.resolve(source.reference(), visiting).values()) {
					glyphs.putIfAbsent(glyph.codepoint(), glyph.inFont(font));
				}
				break;
			default:
				break;
		}
	}

	private void index() {
		for (Map.Entry<String, Map<Integer, Glyph>> font : this.fonts.entrySet()) {
			SpaceSet set = new SpaceSet(font.getKey());
			for (Glyph glyph : font.getValue().values()) {
				if (glyph.kind() == GlyphKind.SPACE) {
					set.add(glyph.advance(), glyph.codepoint());
				} else {
					List<Glyph> list = this.variants.computeIfAbsent(glyph.cell(), key -> new ArrayList<>());
					if (list.stream().noneMatch(other -> other.ascent() == glyph.ascent())) {
						list.add(glyph);
					}
				}
			}
			this.spaces.put(font.getKey(), set);
			if (!font.getKey().equals(DEFAULT_FONT) && (this.bestSpaces == null || set.size() > this.bestSpaces.size())) {
				this.bestSpaces = set;
			}
		}
		for (List<Glyph> list : this.variants.values()) {
			list.sort(Comparator.comparingInt(Glyph::ascent).reversed());
		}
		if (this.bestSpaces == null || this.bestSpaces.isEmpty()) {
			this.bestSpaces = new SpaceSet("");
		}
	}

	public List<String> fonts() {
		return new ArrayList<>(this.fonts.keySet());
	}

	public List<String> glyphFonts() {
		List<String> out = new ArrayList<>();
		for (Map.Entry<String, Map<Integer, Glyph>> font : this.fonts.entrySet()) {
			if (font.getValue().values().stream().anyMatch(glyph -> glyph.kind() == GlyphKind.BITMAP)) {
				out.add(font.getKey());
			}
		}
		return out;
	}

	public String defaultFont() {
		List<String> fonts = this.glyphFonts();
		for (String font : fonts) {
			if (this.bitmaps(font).stream().anyMatch(this::custom)) {
				return font;
			}
		}
		return fonts.isEmpty() ? DEFAULT_FONT : fonts.get(0);
	}

	public List<Glyph> bitmaps(String font) {
		List<Glyph> out = new ArrayList<>();
		for (Glyph glyph : this.fonts.getOrDefault(FontJsonUtil.normalize(font), Map.of()).values()) {
			if (glyph.kind() == GlyphKind.BITMAP) {
				out.add(glyph);
			}
		}
		return out;
	}

	public Glyph glyph(String font, int codepoint) {
		return this.fonts.getOrDefault(FontJsonUtil.normalize(font), Map.of()).get(codepoint);
	}

	public List<Glyph> variants(Glyph glyph) {
		List<Glyph> list = this.variants.get(glyph.cell());
		return list == null ? List.of(glyph) : list;
	}

	public SpaceSet spaces(String font) {
		SpaceSet set = this.spaces.get(FontJsonUtil.normalize(font));
		return set == null ? new SpaceSet(font) : set;
	}

	public SpaceSet bestSpaces() {
		return this.bestSpaces;
	}

	public boolean custom(Glyph glyph) {
		return glyph.kind() == GlyphKind.BITMAP && !VANILLA.contains(FontJsonUtil.normalize(glyph.file()));
	}

	public int advance(Glyph glyph) {
		if (glyph.kind() == GlyphKind.SPACE) {
			return glyph.advance();
		}
		return this.advances.computeIfAbsent(glyph, key -> this.metrics.textWidth(Text.literal(key.character(), Style.EMPTY.withFont(key.font()))));
	}

	public int width(Piece piece) {
		if (piece.isStretch()) {
			return GlyphComposeUtil.spanWidth(piece, this) + 1;
		}
		if (piece.isGlyph()) {
			return this.advance(piece.glyph());
		}
		return this.metrics.textWidth(Text.literal(piece.text(), piece.style()));
	}

	public TextMetrics metrics() {
		return this.metrics;
	}
}
