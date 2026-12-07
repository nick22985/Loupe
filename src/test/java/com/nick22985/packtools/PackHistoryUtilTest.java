package com.nick22985.packtools;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.platform.AtlasInfo;
import com.nick22985.lib.platform.ReloadDiagnostics;
import com.nick22985.lib.platform.ReloadFreeze;
import com.nick22985.lib.platform.ReloadHotspot;
import com.nick22985.lib.platform.ReloadMessage;
import com.nick22985.lib.platform.ReloadPause;
import com.nick22985.lib.platform.ReloadReport;
import com.nick22985.lib.platform.ReloadStage;
import com.nick22985.packtools.util.PackHistoryUtil;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
class PackHistoryUtilTest {
	private static ReloadReport report(long started) {
		return new ReloadReport(started, 4_210_000_000L, false, List.of("file/demo.zip", "vanilla"),
			List.of(new ReloadStage("ModelManager", 2_000_000_000L, 5_000_000L), new ReloadStage("SoundManager", 30_000_000L, 1_000_000L)),
			List.of(new AtlasInfo("minecraft:textures/atlas/blocks.png", 8192, 4096, 2, 4, 900, 23, List.of("demo:block/odd 24x24, mip 3"))),
			100L << 20, 300L << 20, 900L << 20, 4096L << 20, 12, 340, 31, 2_500_000_000L, 2, 3_100_000_000L,
			new ReloadDiagnostics(List.of(new ReloadFreeze(1200, 2_500_000_000L)), List.of(new ReloadPause(1300, 180, "G1 Young Generation", "G1 Evacuation Pause")),
				List.of(new ReloadHotspot(List.of("demo.Atlas.stitch", "demo.Models.bake"), 90)), List.of(new ReloadMessage("WARN", "demo.Models", "Missing model demo:item/x", 3)), 20), "Demo World");
	}

	@Test
	void roundTripsRecords() throws Exception {
		PackSummary pack = new PackSummary("file/demo.zip", "Demo", "local", null, 9, 6430, 2, 524544, 1, 1, 1, 1, 4000,
			List.of(new FontEntry("demo:font/icons.json", 3, 6, List.of("bitmap", "space"))), List.of(new TextureEntry("demo:textures/block/big.png", 1024, 512, 2000)),
			List.of(new PackIssue(PackIssue.DUPLICATE, List.of("demo:textures/a.png", "demo:textures/b.png"), 16, 16, 300, 2)), List.of(new PackIssueTotal(PackIssue.DUPLICATE, 1, 300)));
		List<ReloadRecord> records = List.of(new ReloadRecord(report(2000L), List.of(pack), true), new ReloadRecord(report(1000L), List.of(), false));
		List<ReloadRecord> read = PackHistoryUtil.read(PackHistoryUtil.write(records));
		assertEquals(records, read);
	}

	@Test
	void readsOldRecordsWithoutDiagnostics() throws Exception {
		String json = "{\"format\": \"loupe-reloads\", \"version\": 1, \"reloads\": [{\"started\": 1000, \"nanos\": 5000000}]}";
		assertEquals(ReloadDiagnostics.EMPTY, PackHistoryUtil.read(json).get(0).report().diagnostics());
	}

	@Test
	void sumsAtlasMemory() {
		ReloadRecord record = new ReloadRecord(report(1L), List.of(), false);
		AtlasInfo atlas = record.report().atlases().get(0);
		assertEquals(8192L * 4096 * 4 + 4096L * 2048 * 4 + 2048L * 1024 * 4, record.atlasBytes());
		assertTrue(atlas.mipDropped());
		assertEquals(1, record.mipWarnings());
	}

	@Test
	void rejectsOtherFiles() {
		assertThrows(JsonException.class, () -> PackHistoryUtil.read("{\"packets\": []}"));
	}
}
