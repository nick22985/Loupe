package com.nick22985.designer.glyph;

import com.nick22985.designer.model.Design;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.model.PartGroup;
import com.nick22985.designer.model.PartKind;
import com.nick22985.designer.template.Scope;
import com.nick22985.designer.template.TemplateLayoutUtil;
import com.nick22985.designer.template.TemplateRenderUtil;
import com.nick22985.designer.template.TemplateUtil;
import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.text.Style;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
class TemplateLayoutUtilTest {
	private static final String SPACES = "{\"providers\":[{\"type\":\"space\",\"advances\":{\"\\uf801\":1,\"\\uf802\":2,\"\\uf803\":4,\"\\uf804\":8,\"\\uf805\":16,\"\\uf806\":32,\"\\uf807\":64,\"\\uf811\":-1,\"\\uf812\":-2,\"\\uf813\":-4,\"\\uf814\":-8,\"\\uf815\":-16,\"\\uf816\":-32,\"\\uf817\":-64}}]}";
	private static final String ICONS = "{\"providers\":[{\"type\":\"reference\",\"id\":\"demo:space\"},{\"type\":\"bitmap\",\"file\":\"demo:font/icons.png\",\"ascent\":7,\"height\":8,\"chars\":[\"\\ue000\\ue001\"]}]}";
	private static final String DATA = "{\"title\":\"News\",\"posts\":[{\"name\":\"Patch\",\"body\":\"one two three four five six\",\"fresh\":true},{\"name\":\"Event\",\"body\":\"short\",\"fresh\":false}]}";

	private static GlyphLibrary library() {
		return GlyphLibrary.load(new FontStub(Map.of(
			"demo:font/space.json", List.of(SPACES),
			"demo:font/icons.json", List.of(ICONS)
		)), new WidthStub());
	}

	private static List<Piece> on(List<Piece> pieces, int line) {
		List<Piece> found = new ArrayList<>();
		for (Piece piece : pieces) {
			if (piece.line() == line) {
				found.add(piece);
			}
		}
		return found;
	}

	private static Layout template(GlyphLibrary library) {
		Glyph bar = library.glyph("demo:icons", 0xE000);
		Glyph dot = library.glyph("demo:icons", 0xE001);
		List<Piece> pieces = new ArrayList<>();
		pieces.add(Piece.text("{title}", Style.EMPTY, 0, 0));
		Piece edge = Piece.glyph(bar, Style.EMPTY, 0, 1);
		edge.extend(true);
		pieces.add(edge);
		pieces.add(Piece.text("{post.name}", Style.EMPTY, 12, 1));
		Piece fresh = Piece.glyph(dot, Style.EMPTY, 0, 1);
		fresh.anchor(Anchor.RIGHT);
		fresh.offset(-10);
		fresh.showIf("post.fresh");
		pieces.add(fresh);
		Piece body = Piece.text("{post.body}", Style.EMPTY, 12, 2);
		body.wrap(60);
		pieces.add(body);
		pieces.add(Piece.glyph(bar, Style.EMPTY, 0, 2));
		pieces.get(pieces.size() - 1).extend(true);
		pieces.add(Piece.text("End", Style.EMPTY, 0, 3));
		Section section = new Section(1, 2);
		section.repeat("posts");
		section.as("post");
		return new Layout(pieces, 120, List.of(section));
	}

	@Test
	void repeatsSectionsAndGrowsWrappedLines() throws JsonException {
		GlyphLibrary library = library();
		Scope scope = TemplateUtil.data(DATA);
		Layout filled = TemplateLayoutUtil.fill(template(library), scope, library);
		List<Piece> pieces = filled.pieces();
		assertEquals("News", on(pieces, 0).get(0).text());
		assertEquals(3, on(pieces, 1).size());
		Piece dot = on(pieces, 1).get(2);
		assertEquals(120 - 10 - GlyphComposeUtil.bounds(dot, library)[2], dot.x());
		assertEquals(2, on(pieces, 2).size());
		assertEquals("one two three four five six", on(pieces, 2).get(0).text());
		assertEquals(3, GlyphComposeUtil.lines(GlyphComposeUtil.expand(on(pieces, 2), library)) - 2);
		for (int line = 3; line <= 4; line++) {
			assertEquals(1, on(pieces, line).size());
			assertTrue(on(pieces, line).get(0).isGlyph());
		}
		assertEquals(2, on(pieces, 5).size());
		assertEquals("Event", on(pieces, 5).get(1).text());
		assertEquals("short", on(pieces, 6).get(0).text());
		assertEquals("End", on(pieces, 7).get(0).text());
		assertEquals(8, GlyphComposeUtil.lines(pieces));
	}

	@Test
	void hidesSectionsAndEmptyRows() throws JsonException {
		GlyphLibrary library = library();
		Layout template = template(library);
		template.sections().get(0).showIf("posts.size > 5");
		Layout filled = TemplateLayoutUtil.fill(template, TemplateUtil.data(DATA), library);
		assertEquals("End", on(filled.pieces(), 1).get(0).text());
		List<Piece> pieces = new ArrayList<>();
		Piece gone = Piece.text("Only for staff", Style.EMPTY, 0, 0);
		gone.showIf("staff");
		pieces.add(gone);
		pieces.add(Piece.text("Hello", Style.EMPTY, 0, 2));
		Layout spaced = TemplateLayoutUtil.fill(new Layout(pieces, 0), Scope.EMPTY, library);
		assertEquals(1, spaced.pieces().size());
		assertEquals(1, spaced.pieces().get(0).line());
	}

	@Test
	void savesSectionsAndPieceConditions() {
		GlyphLibrary library = library();
		Layout template = template(library);
		Layout back = LayoutJsonUtil.read(LayoutJsonUtil.write(template.pieces(), template.frame(), template.sections()), library);
		assertEquals(1, back.sections().size());
		Section section = back.sections().get(0);
		assertEquals(1, section.from());
		assertEquals(2, section.to());
		assertEquals("posts", section.repeat());
		assertEquals("post", section.as());
		assertTrue(back.pieces().get(1).extend());
		assertEquals("post.fresh", back.pieces().get(3).showIf());
		assertTrue(LayoutJsonUtil.read(LayoutJsonUtil.write(template.pieces(), 0), library).sections().isEmpty());
	}

	@Test
	void recomposesMessagesBuiltInTheComposer() {
		GlyphLibrary library = library();
		Layout template = template(library);
		Composed raw = GlyphComposeUtil.write(template.pieces(), library, template.frame());
		Design design = new Design();
		Part message = new Part(PartKind.MESSAGE).set("contents", raw.text()).set("width", raw.width())
			.set("layout", LayoutJsonUtil.write(template.pieces(), template.frame(), template.sections()));
		design.add(message);
		design.data().set("enabled", true).set("json", DATA);
		Part out = TemplateRenderUtil.render(design, library).design().parts(PartGroup.BODY).get(0);
		String plain = out.text("contents").plain();
		assertTrue(plain.contains("News"));
		assertTrue(plain.contains("Patch"));
		assertTrue(plain.contains("Event"));
		assertEquals(8, plain.split("\n", -1).length);
		assertTrue(!out.has("layout"));
	}
}
