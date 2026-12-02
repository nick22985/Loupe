package com.nick22985.forensics.api;

import com.nick22985.lib.platform.BlockPos;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
class SessionFilesTest {
	private static final String SERVER = "play.example.net:25566";

	@TempDir
	Path root;

	private Session session(String dimension, long second) {
		Session session = new Session(new SessionKey(SERVER, dimension));
		session.store().add(new Edit(Instant.ofEpochSecond(second), TimePrecision.EXACT, "Steve", Action.DESTROYED, BlockId.of("minecraft:stone"), null, new BlockPos(1, 2, 3), "world", "test", null));
		return session;
	}

	@Test
	void savesLoadsAndLists() throws Exception {
		SessionFiles files = new SessionFiles(this.root);
		files.save(SERVER, "steve-1", Map.of(SessionData.SERVER, SERVER), List.of(this.session(WorldMap.OVERWORLD, 20), this.session("minecraft:the_nether", 10)));
		files.save(SERVER, "steve-2", Map.of(), List.of(this.session(WorldMap.OVERWORLD, 30)));
		files.save(SERVER, "alex", Map.of(), List.of());
		assertTrue(Files.isRegularFile(this.root.resolve("play.example.net_25566/steve-1.fsn")));
		SessionData data = files.load(SERVER, "steve-1");
		assertEquals(2, data.edits().size());
		assertEquals(10, data.edits().get(0).time().getEpochSecond());
		assertEquals(SERVER, data.server());
		assertEquals(List.of("alex", "steve-1", "steve-2"), files.list(SERVER, null));
		assertEquals(List.of("steve-1", "steve-2"), files.list(SERVER, "steve"));
		assertEquals(List.of(), files.list("other", null));
	}

	@Test
	void deletesAndExpires() throws Exception {
		SessionFiles files = new SessionFiles(this.root);
		files.save(SERVER, "a1", Map.of(), List.of());
		files.save(SERVER, "a2", Map.of(), List.of());
		files.save(SERVER, "b", Map.of(), List.of());
		files.save(SERVER, "old", Map.of(), List.of());
		Files.setLastModifiedTime(files.path(SERVER, "old"), FileTime.from(Instant.parse("2020-01-01T00:00:00Z")));
		assertTrue(files.delete(SERVER, "b"));
		assertFalse(files.delete(SERVER, "b"));
		assertEquals(2, files.deletePrefix(SERVER, "a"));
		assertEquals(1, files.expire(SERVER, Instant.parse("2025-01-01T00:00:00Z")));
		assertEquals(List.of(), files.list(SERVER, null));
	}

	@Test
	void rejectsBadNames() {
		SessionFiles files = new SessionFiles(this.root);
		assertFalse(files.validName("../escape"));
		assertFalse(files.validName(".hidden"));
		assertFalse(files.validName(""));
		assertTrue(files.validName("steve-2026-12-02-1405"));
		assertThrows(IllegalArgumentException.class, () -> files.path(SERVER, "a/b"));
		assertEquals(this.root.resolve("_.."), files.folder(".."));
	}
}
