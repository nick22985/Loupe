package com.nick22985.packtools;

import com.nick22985.lib.platform.PackContents;
import com.nick22985.lib.platform.PackFile;
import com.nick22985.packtools.util.PackSummaryUtil;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
class PackSummaryUtilTest {
	private static final String FONT = """
		{"providers": [
		  {"type": "bitmap", "file": "demo:font/icons.png", "ascent": 8, "height": 9, "chars": ["\\uE000\\uE001", "\\uE002\\u0000"]},
		  {"type": "space", "advances": {" ": 4, "\\uF801": -1, "\\uF802": -2}},
		  {"type": "reference", "id": "minecraft:default"}
		]}""";

	@Test
	void countsFilesByFolder() {
		PackContents pack = new PackContents("file/demo.zip", "Demo", "local", List.of(
			new PackFile("demo:textures/block/big.png", 2000, 1024, 512, null, 0L),
			new PackFile("demo:textures/item/small.png", 100, 16, 16, null, 0L),
			new PackFile("demo:textures/item/small.png.mcmeta", 50, -1, -1, null, 0L),
			new PackFile("demo:models/item/a.json", 30, -1, -1, null, 0L),
			new PackFile("demo:items/a.json", 20, -1, -1, null, 0L),
			new PackFile("demo:blockstates/a.json", 20, -1, -1, null, 0L),
			new PackFile("demo:sounds/a.ogg", 4000, -1, -1, null, 0L),
			new PackFile("demo:sounds.json", 10, -1, -1, null, 0L),
			new PackFile("demo:font/icons.json", 200, -1, -1, FONT, 0L)), null);
		PackSummary summary = PackSummaryUtil.summarize(pack);
		assertEquals(9, summary.files());
		assertEquals(6430, summary.bytes());
		assertEquals(2, summary.textures());
		assertEquals(1024L * 512 + 256, summary.pixels());
		assertEquals(1, summary.models());
		assertEquals(1, summary.items());
		assertEquals(1, summary.blockstates());
		assertEquals(1, summary.sounds());
		assertEquals(4000, summary.soundBytes());
		assertEquals("demo:textures/block/big.png", summary.biggest().get(0).path());
		assertEquals(1, summary.fonts().size());
	}

	@Test
	void countsGlyphsPerProvider() {
		FontEntry font = PackSummaryUtil.font(new PackFile("demo:font/icons.json", 200, -1, -1, FONT, 0L));
		assertEquals(3, font.providers());
		assertEquals(6, font.glyphs());
		assertEquals(List.of("bitmap", "space", "reference"), font.types());
	}

	@Test
	void keepsTheBiggestTextures() {
		List<PackFile> files = new ArrayList<>();
		for (int i = 1; i <= 15; i++) {
			files.add(new PackFile("demo:textures/t" + i + ".png", i, i * 16, 16, null, 0L));
		}
		PackSummary summary = PackSummaryUtil.summarize(new PackContents("server", "Server", "server", files, null));
		assertEquals(PackSummaryUtil.BIGGEST, summary.biggest().size());
		assertEquals("demo:textures/t15.png", summary.biggest().get(0).path());
	}

	@Test
	void findsTheFolder() {
		assertEquals("textures", PackSummaryUtil.folder("demo:textures/a/b.png"));
		assertEquals("sounds.json", PackSummaryUtil.folder("demo:sounds.json"));
	}
}
