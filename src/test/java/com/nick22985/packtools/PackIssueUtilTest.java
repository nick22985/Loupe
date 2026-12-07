package com.nick22985.packtools;

import com.nick22985.lib.platform.PackContents;
import com.nick22985.lib.platform.PackFile;
import com.nick22985.packtools.util.PackIssueUtil;
import com.nick22985.packtools.util.PackSummaryUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
class PackIssueUtilTest {
	private static final String SOUNDS = """
		{"music.boss": {"sounds": ["demo:music/boss", {"name": "music/calm", "stream": true}]},
		 "ui.click": {"sounds": [{"name": "ui/click"}, {"name": "music.boss", "type": "event"}]}}""";
	private static final String ATLAS = """
		{"sources": [{"type": "directory", "source": "custom", "prefix": "custom/"}, {"type": "single", "resource": "demo:x"}]}""";

	private static List<PackIssue> find(PackFile... files) {
		return PackIssueUtil.find(List.of(files));
	}

	@Test
	void findsLargeAndBloatedTextures() {
		List<PackIssue> issues = find(new PackFile("demo:textures/big.png", 90_000, 2048, 512, null, 1L),
			new PackFile("demo:textures/padded.png", 8000, 16, 16, null, 2L), new PackFile("demo:textures/fine.png", 200, 16, 16, null, 3L));
		assertEquals(List.of(new PackIssue(PackIssue.LARGE, List.of("demo:textures/big.png"), 2048, 512, 2048L * 512 * 4, 0),
			new PackIssue(PackIssue.BLOATED, List.of("demo:textures/padded.png"), 16, 16, 8000, 1024)), issues);
	}

	@Test
	void countsAnimationFrames() {
		List<PackIssue> issues = find(new PackFile("demo:textures/fire.png", 900, 16, 512, null, 1L),
			new PackFile("demo:textures/fire.png.mcmeta", 40, -1, -1, "{\"animation\": {\"frametime\": 2}}", 2L),
			new PackFile("demo:textures/wide.png", 900, 64, 32, null, 3L),
			new PackFile("demo:textures/wide.png.mcmeta", 40, -1, -1, "{\"animation\": {\"width\": 16, \"height\": 16}}", 4L));
		assertEquals(32, issues.get(0).amount());
		assertEquals(8, issues.get(1).amount());
		assertEquals(0, PackIssueUtil.frames("{\"texture\": {\"blur\": true}}", 16, 32));
		assertEquals(4, PackIssueUtil.frames("{\"animation\": {\"width\": 8}}", 32, 16));
	}

	@Test
	void groupsIdenticalFiles() {
		List<PackIssue> issues = find(new PackFile("demo:textures/a.png", 300, 16, 16, null, 7L), new PackFile("demo:textures/b.png", 300, 16, 16, null, 7L),
			new PackFile("demo:textures/c.png", 300, 16, 16, null, 7L), new PackFile("demo:textures/d.png", 300, 16, 16, null, 8L),
			new PackFile("demo:models/a.json", 300, -1, -1, null, 7L));
		assertEquals(List.of(new PackIssue(PackIssue.DUPLICATE, List.of("demo:textures/a.png", "demo:textures/b.png", "demo:textures/c.png"), 16, 16, 600, 3)), issues);
	}

	@Test
	void groupsIdenticalConfigsApartFromFiles() {
		List<PackIssue> issues = find(new PackFile("demo:items/ruby.json", 120, -1, -1, null, 5L), new PackFile("demo:items/gem.json", 90, -1, -1, null, 5L),
			new PackFile("demo:models/item/ruby.json", 80, -1, -1, null, 6L), new PackFile("demo:font/a.ttf", 4000, -1, -1, null, 6L), new PackFile("demo:font/b.ttf", 4000, -1, -1, null, 6L),
			new PackFile("demo:textures/a.png.mcmeta", 40, -1, -1, "{\"animation\": {}}", 9L), new PackFile("demo:textures/b.png.mcmeta", 40, -1, -1, "{\"animation\": {}}", 9L));
		assertEquals(List.of(new PackIssue(PackIssue.DUPLICATE, List.of("demo:font/a.ttf", "demo:font/b.ttf"), -1, -1, 4000, 2),
			new PackIssue(PackIssue.DUPLICATE_CONFIG, List.of("demo:items/ruby.json", "demo:items/gem.json"), -1, -1, 90, 2)), issues);
	}

	@Test
	void findsLongSoundsThatAreNotStreamed() {
		List<PackIssue> issues = find(new PackFile("demo:sounds.json", 300, -1, -1, SOUNDS, 1L),
			new PackFile("demo:sounds/music/boss.ogg", 3_000_000, -1, -1, null, 2L), new PackFile("demo:sounds/music/calm.ogg", 3_000_000, -1, -1, null, 3L),
			new PackFile("demo:sounds/ui/click.ogg", 9000, -1, -1, null, 4L));
		assertEquals(List.of(new PackIssue(PackIssue.UNSTREAMED, List.of("demo:sounds/music/boss.ogg", "music.boss"), 0, 0, 3_000_000, 0)), issues);
	}

	@Test
	void findsShadersAndAtlasFolders() {
		List<PackIssue> issues = find(new PackFile("minecraft:shaders/core/rendertype_text.vsh", 900, -1, -1, null, 1L),
			new PackFile("minecraft:shaders/post/blur.json", 90, -1, -1, null, 2L), new PackFile("minecraft:atlases/blocks.json", 120, -1, -1, ATLAS, 3L),
			new PackFile("demo:textures/custom/a.png", 100, 32, 32, null, 4L), new PackFile("demo:textures/custom/b/c.png", 100, 16, 16, null, 5L));
		assertTrue(issues.contains(new PackIssue(PackIssue.SHADERS, List.of("minecraft:shaders/core/rendertype_text.vsh"), 0, 0, 900, 0)));
		assertTrue(issues.contains(new PackIssue(PackIssue.ATLAS, List.of("minecraft:atlases/blocks.json", "custom"), 0, 0, (32L * 32 + 16 * 16) * 4, 2)));
		assertEquals(2, issues.size());
	}

	@Test
	void keepsTheWorstOfEachKindAndTotalsAll() {
		List<PackFile> files = new ArrayList<>();
		for (int i = 1; i <= 15; i++) {
			files.add(new PackFile("demo:textures/t" + i + ".png", 100, 512 + i * 16, 512, null, i));
		}
		List<PackIssue> issues = PackIssueUtil.find(files);
		List<PackIssue> kept = PackIssueUtil.keep(issues);
		assertEquals(PackIssueUtil.KEEP, kept.size());
		assertEquals("demo:textures/t15.png", kept.get(0).paths().get(0));
		PackIssueTotal total = PackIssueUtil.totals(issues).get(0);
		assertEquals(15, total.count());
	}

	@Test
	void findsBrokenJsonStereoSoundsAndJunk() {
		PackContents pack = new PackContents("p", "Pack", "local", List.of(new PackFile("demo:models/item/bad.json", 30, -1, -1, null, 1L, List.of(), "2:5:Expected a value", 0),
			new PackFile("demo:sounds/block/hum.ogg", 5000, -1, -1, null, 2L, List.of(), null, 2), new PackFile("demo:sounds/music/theme.ogg", 9000, -1, -1, null, 3L, List.of(), null, 2),
			new PackFile("demo:sounds/block/tick.ogg", 900, -1, -1, null, 4L, List.of(), null, 1)), null,
			List.of(new PackFile("pack.png", 10, -1, -1, null, 0), new PackFile(".DS_Store", 6000, -1, -1, null, 0), new PackFile("assets/demo/textures/item/Gem Big.png", 70, -1, -1, null, 0),
				new PackFile("source/gem.psd", 90000, -1, -1, null, 0), new PackFile("overlay_a/assets/demo/models/Thing.json", 20, -1, -1, null, 0),
				new PackFile("assets/demo/textures/item/gem.png", 70, -1, -1, null, 0)), Map.of(), null);
		List<PackIssue> issues = PackIssueUtil.find(pack, PackContext.EMPTY);
		assertEquals(List.of(new PackIssue(PackIssue.BROKEN, List.of("demo:models/item/bad.json", "2:5:Expected a value"), 0, 0, 30, 0),
			new PackIssue(PackIssue.STEREO, List.of("demo:sounds/block/hum.ogg"), 0, 0, 5000, 2), new PackIssue(PackIssue.JUNK, List.of(".DS_Store"), 0, 0, 6000, 0),
			new PackIssue(PackIssue.INVALID_PATH, List.of("assets/demo/textures/item/Gem Big.png"), 0, 0, 70, 0), new PackIssue(PackIssue.JUNK, List.of("source/gem.psd"), 0, 0, 90000, 0),
			new PackIssue(PackIssue.INVALID_PATH, List.of("overlay_a/assets/demo/models/Thing.json"), 0, 0, 20, 0)), issues);
	}

	@Test
	void findsMissingAndUnusedFiles() {
		PackContents pack = new PackContents("p", "Pack", "local", List.of(
			new PackFile("demo:models/item/gem.json", 80, -1, -1, null, 1L, List.of("minecraft:models/item/generated.json", "demo:textures/item/gem.png", "demo:textures/item/gone.png"), null, 0),
			new PackFile("demo:models/item/rod.json", 80, -1, -1, null, 2L, List.of("demo:textures/item/gone.png"), null, 0), new PackFile("demo:textures/item/gem.png", 70, 16, 16, null, 3L),
			new PackFile("demo:textures/item/spare.png", 70, 32, 32, null, 4L), new PackFile("minecraft:textures/item/stick.png", 70, 16, 16, null, 5L)), null, List.of(), Map.of(),
			Set.of("minecraft:models/item/generated.json", "minecraft:textures/item/stick.png"));
		List<PackIssue> issues = PackIssueUtil.find(pack, new PackContext(Set.of("demo:textures/item/gem.png"), Map.of()));
		assertEquals(List.of(new PackIssue(PackIssue.UNUSED, List.of("demo:textures/item/spare.png"), 32, 32, 32L * 32 * 4, 0),
			new PackIssue(PackIssue.MISSING, List.of("demo:textures/item/gone.png", "demo:models/item/gem.json"), 0, 0, 0, 2)), issues);
	}

	@Test
	void findsVanillaCopiesAndFilesCoveredByAHigherPack() {
		PackContents top = new PackContents("top", "Top", "server", List.of(new PackFile("demo:textures/item/gem.png", 70, 16, 16, null, 1L),
			new PackFile("demo:lang/en_us.json", 40, -1, -1, null, 2L)), null);
		PackContents bottom = new PackContents("bottom", "Bottom", "local", List.of(new PackFile("demo:textures/item/gem.png", 90, 16, 16, null, 3L),
			new PackFile("demo:lang/en_us.json", 40, -1, -1, null, 4L), new PackFile("minecraft:textures/block/dirt.png", 300, 16, 16, null, 5L),
			new PackFile("minecraft:textures/block/stone.png", 300, 16, 16, null, 6L)), null, List.of(),
			Map.of("minecraft:textures/block/dirt.png", 5L, "minecraft:textures/block/stone.png", 99L), null);
		List<PackSummary> summaries = PackSummaryUtil.summarize(List.of(top, bottom));
		assertEquals(List.of(), summaries.get(0).issues());
		assertEquals(List.of(new PackIssue(PackIssue.VANILLA, List.of("minecraft:textures/block/dirt.png"), 16, 16, 300, 0),
			new PackIssue(PackIssue.HIDDEN, List.of("demo:textures/item/gem.png", "Top"), 16, 16, 90, 0)), summaries.get(1).issues());
	}
}
