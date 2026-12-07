package com.nick22985.designer.glyph;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextDialect;
import com.nick22985.lib.text.TextSpan;
import com.nick22985.lib.util.JsonUtil;
import com.nick22985.lib.util.TextCodecUtil;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class LayoutJsonUtil {
	private LayoutJsonUtil() {
	}

	public static String write(List<Piece> pieces, int frame) {
		return write(pieces, frame, List.of());
	}

	public static String write(List<Piece> pieces, int frame, List<Section> sections) {
		Map<String, Object> map = new LinkedHashMap<>();
		if (frame > 0) {
			map.put("frame", frame);
		}
		List<Object> list = new ArrayList<>();
		for (Piece piece : pieces) {
			list.add(piece(piece));
		}
		map.put("pieces", list);
		if (!sections.isEmpty()) {
			List<Object> blocks = new ArrayList<>();
			for (Section section : sections) {
				blocks.add(section(section));
			}
			map.put("sections", blocks);
		}
		return JsonUtil.write(map);
	}

	public static Layout read(String json, GlyphLibrary library) {
		List<Piece> pieces = new ArrayList<>();
		if (json == null || json.isBlank()) {
			return new Layout(pieces, 0);
		}
		Map<String, Object> map;
		try {
			map = JsonUtil.parseObject(json);
		} catch (JsonException e) {
			return new Layout(pieces, 0);
		}
		if (map.get("pieces") instanceof List) {
			for (Object element : (List<?>) map.get("pieces")) {
				if (element instanceof Map) {
					Piece piece = piece((Map<?, ?>) element, library);
					if (piece != null) {
						pieces.add(piece);
					}
				}
			}
		}
		List<Section> sections = new ArrayList<>();
		if (map.get("sections") instanceof List) {
			for (Object element : (List<?>) map.get("sections")) {
				if (element instanceof Map) {
					sections.add(section((Map<?, ?>) element));
				}
			}
		}
		return new Layout(pieces, number(map.get("frame")), sections);
	}

	private static Map<String, Object> section(Section section) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("from", section.from());
		map.put("to", section.to());
		if (!section.repeat().isBlank()) {
			map.put("repeat", section.repeat());
			map.put("as", section.as());
		}
		if (!section.showIf().isBlank()) {
			map.put("show_if", section.showIf());
		}
		return map;
	}

	private static Section section(Map<?, ?> map) {
		Section section = new Section(number(map.get("from")), number(map.get("to")));
		section.repeat(map.get("repeat") == null ? "" : String.valueOf(map.get("repeat")));
		section.as(map.get("as") == null ? "" : String.valueOf(map.get("as")));
		section.showIf(map.get("show_if") == null ? "" : String.valueOf(map.get("show_if")));
		return section;
	}

	private static Map<String, Object> piece(Piece piece) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("kind", piece.kind().name().toLowerCase(Locale.ROOT));
		map.put("x", piece.x());
		map.put("line", piece.line());
		if (piece.anchor() != Anchor.LEFT) {
			map.put("anchor", piece.anchor().id());
			map.put("offset", piece.offset());
		}
		map.put("style", TextCodecUtil.toTree(Text.literal("x", piece.style()), TextDialect.NBT));
		if (!piece.showIf().isBlank()) {
			map.put("show_if", piece.showIf());
		}
		if (piece.extend()) {
			map.put("extend", true);
		}
		if (piece.isText()) {
			map.put("text", piece.text());
			if (piece.wrap() > 0) {
				map.put("wrap", piece.wrap());
			}
			return map;
		}
		map.put("glyph", glyph(piece.glyph()));
		if (piece.isStretch()) {
			if (piece.capLeft() != null) {
				map.put("left", glyph(piece.capLeft()));
			}
			if (piece.capRight() != null) {
				map.put("right", glyph(piece.capRight()));
			}
			map.put("span", piece.span());
			map.put("pad", piece.pad());
			if (!piece.label().isEmpty()) {
				map.put("label", TextCodecUtil.toTree(piece.label(), TextDialect.NBT));
			}
		}
		return map;
	}

	private static Piece piece(Map<?, ?> map, GlyphLibrary library) {
		Style style = style(map.get("style"));
		int x = number(map.get("x"));
		int line = Math.max(0, number(map.get("line")));
		String kind = String.valueOf(map.get("kind"));
		Piece piece;
		if ("text".equals(kind)) {
			piece = Piece.text(String.valueOf(map.get("text") == null ? "" : map.get("text")), style, x, line);
			piece.wrap(number(map.get("wrap")));
		} else {
			Glyph glyph = glyph(map.get("glyph"), library);
			if (glyph == null) {
				return null;
			}
			if ("stretch".equals(kind)) {
				piece = Piece.stretch(glyph, style, x, line);
				piece.capLeft(glyph(map.get("left"), library));
				piece.capRight(glyph(map.get("right"), library));
				piece.span(number(map.get("span")));
				piece.pad(map.containsKey("pad") ? number(map.get("pad")) : Piece.PAD);
				piece.label(map.containsKey("label") ? TextCodecUtil.fromTree(map.get("label")) : Text.EMPTY);
			} else {
				piece = Piece.glyph(glyph, style, x, line);
			}
		}
		piece.anchor(Anchor.byId(map.get("anchor")));
		piece.offset(number(map.get("offset")));
		piece.showIf(map.get("show_if") == null ? "" : String.valueOf(map.get("show_if")));
		piece.extend(Boolean.TRUE.equals(map.get("extend")));
		return piece;
	}

	private static Map<String, Object> glyph(Glyph glyph) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("font", glyph.font());
		map.put("code", glyph.codepoint());
		return map;
	}

	private static Glyph glyph(Object value, GlyphLibrary library) {
		if (!(value instanceof Map)) {
			return null;
		}
		Map<?, ?> map = (Map<?, ?>) value;
		return library.glyph(String.valueOf(map.get("font")), number(map.get("code")));
	}

	private static Style style(Object tree) {
		if (tree == null) {
			return Style.EMPTY;
		}
		for (TextSpan span : TextCodecUtil.fromTree(tree).flatten()) {
			if (!span.text().isEmpty()) {
				return span.style();
			}
		}
		return Style.EMPTY;
	}

	private static int number(Object value) {
		return value instanceof Number ? ((Number) value).intValue() : 0;
	}
}
