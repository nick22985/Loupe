package com.nick22985.designer.export;

import com.nick22985.designer.glyph.GlyphLibrary;
import com.nick22985.designer.model.Design;
import com.nick22985.designer.util.PaperCodeUtil;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
class PaperCodeUtilTest {
	private static List<String> names(PaperExport export) {
		return export.files().stream().map(SourceFile::name).toList();
	}

	private static String file(PaperExport export, String name) {
		return export.files().stream().filter(file -> file.name().equals(name)).findFirst().orElseThrow().content();
	}

	@Test
	void writesLoopsAndConditions() {
		PaperExport export = PaperCodeUtil.export(PaperCodeTestData.quests(), PaperCodeTestData.library());
		String code = export.main().content();
		assertEquals("QuestsDialogUtil.java", export.main().name());
		assertTrue(code.contains("public static Dialog create(QuestsData data)"));
		assertTrue(code.contains("for (Quest quest : data.quests())"));
		assertTrue(code.contains("if (!quest.done() && data.coins() >= 100)"));
		assertTrue(code.contains("if (data.quests().size() == 0)"));
		assertTrue(code.contains("escape("));
		assertTrue(code.contains("DialogType.multiAction(buttons).exitAction(exit).columns(1).build()"));
		assertEquals(List.of("QuestsDialogUtil.java", "QuestsData.java", "Quest.java"), names(export));
		assertTrue(file(export, "QuestsData.java").contains("List<Quest> quests"));
		assertTrue(export.warnings().isEmpty(), export.warnings().toString());
	}

	@Test
	void writesGlyphLayoutRuntime() {
		GlyphLibrary library = PaperCodeTestData.library();
		PaperExport export = PaperCodeUtil.export(PaperCodeTestData.news(library), library);
		String code = export.main().content();
		assertTrue(code.contains("DialogGlyphLayout"));
		assertTrue(code.contains("for (Post post : data.posts())"));
		assertTrue(code.contains("if (post.fresh())"));
		assertTrue(names(export).containsAll(List.of("DialogGlyphLayout.java", "DialogGlyphPiece.java", "DialogGlyph.java", "DialogFontUtil.java")));
		String fonts = file(export, "DialogFontUtil.java");
		assertTrue(fonts.contains("DialogFontUtil.spaces(\"demo:icons\""));
		assertTrue(fonts.contains("DialogFontUtil.widths(\"minecraft:default\""));
		for (SourceFile source : export.files()) {
			assertFalse(source.content().matches("(?s).*%[A-Z_]+%.*"), source.name());
		}
	}

	@Test
	void plainDesignNeedsNoData() {
		PaperExport export = PaperCodeUtil.export(PaperCodeTestData.plain(), null);
		assertEquals(1, export.files().size());
		assertTrue(export.main().content().contains("public static Dialog create()"));
		assertTrue(export.main().content().contains("DialogType.confirmation("));
	}

	@Test
	void warnsAboutMissingSampleValues() {
		Design design = PaperCodeTestData.quests();
		design.data().set("json", "{\"player\":\"Alex\",\"quests\":[]}");
		PaperExport export = PaperCodeUtil.export(design, null);
		assertTrue(export.warnings().stream().anyMatch(warning -> warning.contains("{coins}")), export.warnings().toString());
	}

	@Test
	void warnsAboutInvalidData() {
		Design design = PaperCodeTestData.quests();
		design.data().set("json", "{not json");
		PaperExport export = PaperCodeUtil.export(design, null);
		assertTrue(export.warnings().stream().anyMatch(warning -> warning.contains("isn't valid JSON")));
	}
}
