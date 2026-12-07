package com.nick22985.designer.glyph;

import com.nick22985.designer.SnippetStore;
import com.nick22985.lib.text.Style;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
class SnippetStoreTest {
	@TempDir
	Path dir;

	@Test
	void savesListsLoadsAndDeletes() throws IOException {
		GlyphLibrary library = GlyphLibrary.load(new FontStub(Map.of()), new WidthStub());
		SnippetStore store = new SnippetStore(this.dir);
		assertTrue(store.list().isEmpty());
		String name = store.save("Header Row", List.of(Piece.text("Hi", Style.EMPTY, 4, 0)));
		assertEquals(List.of(name), store.list());
		Layout layout = store.load(name, library);
		assertEquals(1, layout.pieces().size());
		assertEquals("Hi", layout.pieces().get(0).text());
		assertEquals(4, layout.pieces().get(0).x());
		store.delete(name);
		assertTrue(store.list().isEmpty());
	}
}
