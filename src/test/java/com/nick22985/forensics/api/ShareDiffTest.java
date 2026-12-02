package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.DiffUtil;
import com.nick22985.forensics.api.util.ShareUtil;
import com.nick22985.lib.platform.BlockPos;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
class ShareDiffTest {
	private static Edit edit(long second, String player) {
		return new Edit(Instant.ofEpochSecond(second), TimePrecision.EXACT, player, Action.DESTROYED, BlockId.of("minecraft:diamond_ore"), null, new BlockPos((int) second, 12, 0), "world", "test", null);
	}

	@Test
	void shareCodeRoundTrips() throws IOException {
		List<Edit> edits = List.of(edit(1, "Steve"), edit(2, "Alex"));
		List<Annotation> notes = List.of(new Annotation(new BlockPos(1, 2, 3), "world", Instant.EPOCH, "look | here"));
		String code = ShareUtil.encode(Map.of(SessionData.ZONE, "UTC"), edits, notes);
		assertTrue(ShareUtil.looksLikeCode(code));
		SessionData data = ShareUtil.decode("  " + code + "\n");
		assertEquals(edits, data.edits());
		assertEquals(notes, data.annotations());
	}

	@Test
	void damagedCodesAreRejected() {
		assertThrows(IOException.class, () -> ShareUtil.decode("FSN2:@@@"));
		assertThrows(IOException.class, () -> ShareUtil.decode("FSN2:eJw"));
		assertThrows(IOException.class, () -> ShareUtil.decode("hello"));
	}

	@Test
	void diffSplitsNewGoneAndShared() {
		SessionDiff diff = DiffUtil.diff(List.of(edit(1, "Steve"), edit(2, "Alex")), List.of(edit(2, "Alex"), edit(3, "Steve"), edit(4, "Steve"), edit(5, "Alex")));
		assertEquals(3, diff.onlyNewer().size());
		assertEquals(1, diff.onlyOlder().size());
		assertEquals(1, diff.shared());
		assertEquals(List.of("Steve", "Alex"), List.copyOf(diff.newerByPlayer().keySet()));
		assertEquals(2, diff.newerByPlayer().get("Steve"));
	}
}
