package com.nick22985.designer.glyph;

import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.ClickAction;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextSpan;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
class GlyphComposeUtilTest {
	private static final String SPACES = "{\"providers\":[{\"type\":\"space\",\"advances\":{\"\\uf801\":1,\"\\uf802\":2,\"\\uf803\":4,\"\\uf804\":8,\"\\uf805\":16,\"\\uf806\":32,\"\\uf807\":64,\"\\uf811\":-1,\"\\uf812\":-2,\"\\uf813\":-4,\"\\uf814\":-8,\"\\uf815\":-16,\"\\uf816\":-32,\"\\uf817\":-64}}]}";
	private static final String ICONS = "{\"providers\":[{\"type\":\"reference\",\"id\":\"demo:space\"},{\"type\":\"bitmap\",\"file\":\"demo:font/icons.png\",\"ascent\":7,\"height\":8,\"chars\":[\"\\ue000\\ue001\",\"\\ue002\\u0000\"]}]}";
	private static final String LOW = "{\"providers\":[{\"type\":\"bitmap\",\"file\":\"demo:font/icons.png\",\"ascent\":-2,\"height\":8,\"chars\":[\"\\ue000\\ue001\",\"\\ue002\\u0000\"]}]}";
	private static final String OVERRIDE = "{\"providers\":[{\"type\":\"bitmap\",\"file\":\"demo:font/other.png\",\"ascent\":3,\"height\":4,\"chars\":[\"\\ue000\"]}]}";
	private static final String LOOP = "{\"providers\":[{\"type\":\"reference\",\"id\":\"demo:loop_b\"}]}";
	private static final String LOOP_BACK = "{\"providers\":[{\"type\":\"reference\",\"id\":\"demo:loop\"},{\"type\":\"space\",\"advances\":{\"\\uf900\":3}}]}";

	private static GlyphLibrary library() {
		return GlyphLibrary.load(new FontStub(Map.of(
			"demo:font/space.json", List.of(SPACES),
			"demo:font/icons.json", List.of(OVERRIDE, ICONS),
			"demo:font/icons_low.json", List.of(LOW),
			"demo:font/loop.json", List.of(LOOP),
			"demo:font/loop_b.json", List.of(LOOP_BACK)
		)), new WidthStub());
	}

	@Test
	void loadsFontsReferencesAndVariants() {
		GlyphLibrary library = library();
		assertEquals("demo:icons", library.defaultFont());
		Glyph top = library.glyph("demo:icons", 0xE000);
		assertEquals("demo:font/other.png", top.file());
		assertEquals(3, library.bitmaps("demo:icons").size());
		assertEquals(GlyphKind.SPACE, library.glyph("demo:icons", 0xF803).kind());
		assertEquals("demo:icons", library.glyph("demo:icons", 0xF803).font());
		Glyph low = library.glyph("demo:icons_low", 0xE001);
		List<Glyph> variants = library.variants(library.glyph("demo:icons", 0xE001));
		assertEquals(2, variants.size());
		assertEquals(7, variants.get(0).ascent());
		assertEquals(low, variants.get(1));
		assertNotNull(library.glyph("demo:loop_b", 0xF900));
		assertTrue(library.custom(top));
		assertEquals(11, library.advance(top));
	}

	@Test
	void flagsArtOutsideTheMessageFrame() {
		GlyphLibrary library = library();
		Glyph icon = library.glyph("demo:icons", 0xE001);
		Glyph low = library.glyph("demo:icons_low", 0xE002);
		List<Piece> pieces = new ArrayList<>();
		pieces.add(Piece.glyph(icon, Style.EMPTY, 0, 0));
		assertFalse(GlyphComposeUtil.overflows(pieces, library));
		pieces.add(Piece.glyph(low, Style.EMPTY, 20, 0));
		assertTrue(GlyphComposeUtil.overflows(pieces, library));
		pieces.add(Piece.text("Hi", Style.EMPTY, 0, 1));
		assertFalse(GlyphComposeUtil.overflows(pieces, library));
	}

	@Test
	void composesLinesThatCenterTogether() {
		GlyphLibrary library = library();
		Glyph icon = library.glyph("demo:icons", 0xE001);
		Glyph low = library.glyph("demo:icons_low", 0xE002);
		List<Piece> pieces = new ArrayList<>();
		pieces.add(Piece.glyph(icon, Style.EMPTY, 0, 0));
		pieces.add(Piece.glyph(icon, Style.EMPTY, 40, 0));
		pieces.add(Piece.glyph(low, Style.EMPTY, 30, 0));
		pieces.add(Piece.text("Hi", Style.EMPTY.withClickEvent(new ClickEvent(ClickAction.RUN_COMMAND, "/say hi")), 5, 1));
		Composed composed = GlyphComposeUtil.write(pieces, library);
		assertEquals(51, composed.extent());
		assertEquals(2, composed.lines());
		assertEquals(0, composed.inexact());
		assertEquals(59, composed.width());
		String plain = composed.text().plain();
		assertTrue(plain.contains("\n"));
		assertFalse(plain.contains(" "));

		List<Piece> back = GlyphComposeUtil.read(composed.text(), library);
		assertEquals(4, back.size());
		assertPiece(back, 0xE001, 0, 0);
		assertPiece(back, 0xE001, 40, 0);
		assertPiece(back, 0xE002, 30, 0);
		Piece text = back.stream().filter(piece -> !piece.isGlyph()).findFirst().orElseThrow();
		assertEquals("Hi", text.text());
		assertEquals(5, text.x());
		assertEquals(1, text.line());
		assertEquals("/say hi", text.style().clickEvent().value());
		assertEquals(GlyphComposeUtil.write(back, library).text(), composed.text());
	}

	@Test
	void stretchesCapsAndFillAroundALabel() {
		GlyphLibrary library = library();
		Piece chip = Piece.stretch(library.glyph("demo:icons", 0xE001), Style.EMPTY, 0, 0);
		chip.capLeft(library.glyph("demo:icons", 0xE000));
		chip.capRight(library.glyph("demo:icons", 0xE002));
		chip.span(40);
		List<Piece> flat = GlyphComposeUtil.expand(List.of(chip), library);
		assertEquals(4, flat.size());
		assertPiece(flat, 0xE000, 0, 0);
		assertPiece(flat, 0xE001, 10, 0);
		assertPiece(flat, 0xE001, 20, 0);
		assertPiece(flat, 0xE002, 30, 0);
		assertEquals(40, GlyphComposeUtil.bounds(chip, library)[2]);

		chip.span(0);
		chip.pad(10);
		chip.label(Text.literal("Hi"));
		flat = GlyphComposeUtil.expand(List.of(chip), library);
		Piece label = flat.stream().filter(Piece::isText).findFirst().orElseThrow();
		assertEquals("Hi", label.text());
		assertEquals(10, label.x());
		assertEquals(32, GlyphComposeUtil.bounds(chip, library)[2]);
	}

	@Test
	void anchorsFollowTheFrameEdges() {
		GlyphLibrary library = library();
		Composition composition = new Composition(library);
		composition.frame(100);
		Piece chip = Piece.stretch(library.glyph("demo:icons", 0xE001), Style.EMPTY, 68, 0);
		chip.capLeft(library.glyph("demo:icons", 0xE000));
		chip.capRight(library.glyph("demo:icons", 0xE002));
		chip.pad(10);
		chip.label(Text.literal("Hi"));
		composition.add(chip);
		composition.anchor(chip, Anchor.RIGHT);
		assertEquals(0, chip.offset());
		chip.label(Text.literal("Hiya"));
		composition.changed();
		assertEquals(56, chip.x());

		Piece icon = composition.add(Piece.glyph(library.glyph("demo:icons", 0xE001), Style.EMPTY, 45, 1));
		composition.anchor(icon, Anchor.CENTER);
		assertEquals(0, icon.offset());
		assertEquals(101, composition.compose().extent());

		composition.frame(0);
		assertEquals(Anchor.LEFT, chip.anchor());
		assertEquals(Anchor.LEFT, icon.anchor());
	}

	@Test
	void padsLayeredLinesToTheirPeak() {
		GlyphLibrary library = library();
		Piece backdrop = Piece.stretch(library.glyph("demo:icons", 0xE001), Style.EMPTY, 0, 0);
		backdrop.span(40);
		List<Piece> pieces = new ArrayList<>();
		pieces.add(backdrop);
		pieces.add(Piece.glyph(library.glyph("demo:icons", 0xE000), Style.EMPTY, 5, 0));
		pieces.add(Piece.glyph(library.glyph("demo:icons", 0xE002), Style.EMPTY, 0, 1));
		Composed composed = GlyphComposeUtil.write(pieces, library);
		assertEquals(41, composed.extent());
		assertEquals(0, composed.inexact());
		assertEquals(0, GlyphComposeUtil.overshoots(composed.text(), library));
		assertTrue(composed.text().plain().indexOf('\ue000') > composed.text().plain().lastIndexOf('\ue001'));

		Text raw = Text.fromSpans(List.of(new TextSpan("\ue000\ue000\ue000\uf816\n\ue000", Style.EMPTY.withFont("demo:icons"))));
		assertEquals(1, GlyphComposeUtil.overshoots(raw, library));
	}

	@Test
	void savesLayoutsThatRebuildTheSameText() {
		GlyphLibrary library = library();
		Piece chip = Piece.stretch(library.glyph("demo:icons", 0xE001), Style.EMPTY.withColor(0x55FF55), 10, 0);
		chip.capLeft(library.glyph("demo:icons", 0xE000));
		chip.span(30);
		chip.label(Text.literal("Go"));
		chip.anchor(Anchor.CENTER);
		chip.offset(2);
		Piece text = Piece.text("A long line", Style.EMPTY, 0, 1);
		text.wrap(30);
		Piece missing = Piece.glyph(Glyph.bitmap("demo:gone", 0xE000, 7, 8, "demo:font/gone.png", 0, 0), Style.EMPTY, 0, 2);
		List<Piece> pieces = List.of(chip, text, missing);
		String json = LayoutJsonUtil.write(pieces, 80);
		Layout layout = LayoutJsonUtil.read(json, library);
		assertEquals(80, layout.frame());
		assertEquals(2, layout.pieces().size());
		Piece back = layout.pieces().get(0);
		assertTrue(back.isStretch());
		assertEquals(Anchor.CENTER, back.anchor());
		assertEquals(2, back.offset());
		assertEquals(30, back.span());
		assertEquals("Go", back.label().plain());
		assertEquals(30, layout.pieces().get(1).wrap());
		assertTrue(GlyphComposeUtil.same(GlyphComposeUtil.write(layout.pieces(), library, 80).text(), GlyphComposeUtil.write(pieces.subList(0, 2), library, 80).text()));
		assertTrue(LayoutJsonUtil.read("not json", library).pieces().isEmpty());
	}

	@Test
	void comparesTextBySpansNotTree() {
		Text split = Text.fromSpans(List.of(new TextSpan("a", Style.EMPTY), new TextSpan("b", Style.EMPTY)));
		assertTrue(GlyphComposeUtil.same(split, Text.literal("ab")));
		assertFalse(GlyphComposeUtil.same(split, Text.literal("ab", Style.EMPTY.withColor(0xFF0000))));
	}

	@Test
	void readsPlainMessagesAsCenteredText() {
		GlyphLibrary library = library();
		List<Piece> pieces = GlyphComposeUtil.read(Text.literal("ab\nabcd"), library);
		assertEquals(2, pieces.size());
		assertEquals(6, pieces.get(0).x());
		assertEquals(0, pieces.get(1).x());
	}

	private static void assertPiece(List<Piece> pieces, int codepoint, int x, int line) {
		assertTrue(pieces.stream().anyMatch(piece -> piece.isGlyph() && piece.glyph().codepoint() == codepoint && piece.x() == x && piece.line() == line), "no glyph " + Integer.toHexString(codepoint) + " at " + x + "," + line);
	}
}
