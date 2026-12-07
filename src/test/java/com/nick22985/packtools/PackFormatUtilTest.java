package com.nick22985.packtools;

import com.nick22985.packtools.util.PackFormatUtil;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
class PackFormatUtilTest {
	@Test
	void shortensAtlasIds() {
		assertEquals("minecraft:blocks", PackFormatUtil.atlas("minecraft:textures/atlas/blocks.png"));
		assertEquals("demo:gui", PackFormatUtil.atlas("demo:gui"));
	}

	@Test
	void dropsTheVanillaNamespaceFromStages() {
		assertEquals("models (ModelManager)", PackFormatUtil.stage("minecraft:models (ModelManager)"));
		assertEquals("demo:icons", PackFormatUtil.stage("demo:icons"));
	}

	@Test
	void sortsPacksByWhereTheyCameFrom() {
		assertTrue(PackFormatUtil.serverPack("server/0/3f2a91c0-1111-2222-3333-444455556666"));
		assertTrue(PackFormatUtil.serverPack("server"));
		assertFalse(PackFormatUtil.serverPack("file/server.zip"));
		assertEquals("3f2a91c0", PackFormatUtil.serverTag("server/0/3f2a91c0-1111-2222-3333-444455556666"));
		assertEquals("", PackFormatUtil.serverTag("server"));
		assertTrue(PackFormatUtil.worldPack("world"));
		assertEquals("Demo Pack", PackFormatUtil.localPack("file/Demo Pack.zip"));
		assertEquals("demo_folder", PackFormatUtil.localPack("file/demo_folder"));
		assertNull(PackFormatUtil.localPack("vanilla"));
	}

	@Test
	void escapesTableCells() {
		assertEquals("a \\| b c", PackFormatUtil.cell("a | b\nc"));
	}

	@Test
	void keepsOnlyJvmFlagsWithoutPaths() {
		List<String> arguments = List.of("-Xmx4G", "-XX:+UseG1GC", "-XX:HeapDumpPath=/home/demo/dumps", "-Djava.library.path=/opt/natives", "-Xss2M");
		assertEquals(List.of("-Xmx4G", "-XX:+UseG1GC", "-Xss2M"), PackFormatUtil.jvmFlags(arguments));
	}

	@Test
	void findsTheFirstFrameOutsideTheJdk() {
		assertEquals(2, PackFormatUtil.ownFrame(List.of("java.util.HashMap.get", "jdk.internal.misc.Unsafe.park", "demo.Atlas.stitch", "demo.Models.bake")));
		assertEquals(0, PackFormatUtil.ownFrame(List.of("java.lang.Thread.sleep")));
	}

	@Test
	void formatsPercentAndLogLines() {
		assertEquals("25%", PackFormatUtil.percent(1, 4));
		assertEquals("0%", PackFormatUtil.percent(1, 0));
		assertEquals("a b  c", PackFormatUtil.line("a\nb\r\n\tc"));
		assertEquals("ModelManager", PackFormatUtil.logger("net.minecraft.client.resources.model.ModelManager"));
	}
}
