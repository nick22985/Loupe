package com.nick22985.lib.update;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nick22985.lib.log.StdoutLog;
import com.nick22985.lib.util.HexUtil;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
class UpdateInstallerTest {
	private static final byte[] NEW_JAR = "new jar".getBytes(StandardCharsets.UTF_8);

	@TempDir
	Path temp;

	@Test
	void downloadsThenSwapsOnApply() throws Exception {
		Path mods = Files.createDirectories(this.temp.resolve("mods"));
		Path old = Files.writeString(mods.resolve("nbteditor-1.0.0+26.3.jar"), "old jar");
		UpdatePlan plan = this.plan(old, this.sha256(NEW_JAR));
		Path updates = this.temp.resolve("updates");
		UpdateInstaller installer = new UpdateInstaller(updates, (asset, out) -> Files.write(out, NEW_JAR), new StdoutLog("test"));
		installer.download(plan, count -> {
		});
		assertEquals("1.1.0", installer.pendingVersion());
		assertTrue(Files.exists(old));

		UpdateInstaller reloaded = new UpdateInstaller(updates, (asset, out) -> {
		}, new StdoutLog("test"));
		reloaded.load();
		assertEquals("1.1.0", reloaded.pendingVersion());
		reloaded.apply();

		assertFalse(Files.exists(old));
		assertArrayEquals(NEW_JAR, Files.readAllBytes(mods.resolve("nbteditor-1.1.0+26.3.jar")));
		assertNull(reloaded.pendingVersion());
		assertFalse(Files.exists(updates.resolve("pending.txt")));
		try (var listing = Files.list(mods)) {
			assertEquals(1, listing.count());
		}
	}

	@Test
	void replacesSeveralJarsWithOne() throws Exception {
		Path mods = Files.createDirectories(this.temp.resolve("mods"));
		Path lib = Files.writeString(mods.resolve("nick22985lib-1.0.0+26.3.jar"), "old lib");
		Path editor = Files.writeString(mods.resolve("nbteditor-1.0.0+26.3.jar"), "old editor");
		ReleaseAsset asset = new ReleaseAsset("loupe-1.1.0.jar", "https://example.com/all.jar", NEW_JAR.length, this.sha256(NEW_JAR));
		Release release = new Release("1.1.0", "Loupe 1.1.0", "", "https://example.com", false, List.of(asset));
		UpdatePlan plan = new UpdatePlan(release, List.of(new UpdateFile(List.of(lib, editor), asset, mods.resolve(asset.name()))), List.of());
		Path updates = this.temp.resolve("updates");
		new UpdateInstaller(updates, (download, out) -> Files.write(out, NEW_JAR), new StdoutLog("test")).download(plan, count -> {
		});

		UpdateInstaller reloaded = new UpdateInstaller(updates, (download, out) -> {
		}, new StdoutLog("test"));
		reloaded.load();
		reloaded.apply();

		assertFalse(Files.exists(lib));
		assertFalse(Files.exists(editor));
		assertArrayEquals(NEW_JAR, Files.readAllBytes(mods.resolve("loupe-1.1.0.jar")));
		assertNull(reloaded.pendingVersion());
	}

	@Test
	void rejectsBadChecksum() throws IOException {
		Path old = Files.writeString(Files.createDirectories(this.temp.resolve("mods")).resolve("nbteditor-1.0.0+26.3.jar"), "old jar");
		UpdateInstaller installer = new UpdateInstaller(this.temp.resolve("updates"), (asset, out) -> Files.write(out, NEW_JAR), new StdoutLog("test"));
		assertThrows(IOException.class, () -> installer.download(this.plan(old, "00"), count -> {
		}));
		assertNull(installer.pendingVersion());
		installer.apply();
		assertTrue(Files.exists(old));
	}

	private UpdatePlan plan(Path old, String sha256) {
		ReleaseAsset asset = new ReleaseAsset("nbteditor-1.1.0+26.3.jar", "https://example.com/n.jar", NEW_JAR.length, sha256);
		Release release = new Release("1.1.0", "Loupe 1.1.0", "", "https://example.com", false, List.of(asset));
		UpdateFile file = new UpdateFile(List.of(old), asset, old.resolveSibling(asset.name()));
		return new UpdatePlan(release, List.of(file), List.of());
	}

	private String sha256(byte[] data) throws Exception {
		return HexUtil.encode(MessageDigest.getInstance("SHA-256").digest(data));
	}
}
