package com.nick22985.builder.runner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
class ScriptStoreTest {
	@TempDir
	Path dir;

	@Test
	void savesListsRenamesAndDeletesScripts() throws IOException {
		ScriptStore store = new ScriptStore(this.dir);
		assertEquals(List.of(), store.list());
		store.save("spawn flags", "/rg flag __global__ tnt deny");
		store.save("Arena", "/time set day");
		Files.writeString(this.dir.resolve("scripts").resolve("notes.md"), "not a script");
		assertEquals(List.of("Arena", "spawn flags"), store.list());
		assertEquals("/rg flag __global__ tnt deny", store.load("spawn flags"));
		store.rename("spawn flags", "Global flags");
		assertFalse(store.exists("spawn flags"));
		assertEquals("/rg flag __global__ tnt deny", store.load("Global flags"));
		store.delete("Arena");
		assertEquals(List.of("Global flags"), store.list());
	}

	@Test
	void namesCantEscapeTheFolder() throws IOException {
		ScriptStore store = new ScriptStore(this.dir);
		store.save("../outside", "say hi");
		assertTrue(Files.isRegularFile(this.dir.resolve("scripts").resolve("_.._outside.txt")));
		assertFalse(Files.exists(this.dir.resolve("outside.txt")));
	}
}
