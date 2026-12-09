package com.nick22985.packettools.packets;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.platform.PacketBundle;
import com.nick22985.lib.platform.PacketField;
import com.nick22985.lib.platform.PacketMessage;
import com.nick22985.packettools.packets.rate.PacketRate;
import com.nick22985.packettools.packets.util.PacketLogFileUtil;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
class PacketLogFileUtilTest {
	@TempDir
	Path dir;

	private static List<PacketMessage> messages() {
		PacketField item = new PacketField("item", "minecraft:stick", List.of(PacketField.of("count", "3"), PacketField.of("name", "Line \"one\"\nLine two")));
		return List.of(
			new PacketMessage(1000L, true, "minecraft:bundle", List.of(new PacketField("packets", "2", List.of(PacketField.of("[0]", "minecraft:system_chat"), PacketField.of("[1]", "demo:ping")))), new PacketBundle(7, PacketBundle.HEADER, 2)),
			new PacketMessage(1001L, true, "minecraft:system_chat", List.of(PacketField.of("content", "Hello"), PacketField.of("overlay", "false")), new PacketBundle(7, 0, 2)),
			new PacketMessage(1002L, true, "demo:ping", List.of(), new PacketBundle(7, 1, 2)),
			new PacketMessage(1500L, false, "minecraft:set_creative_mode_slot", List.of(PacketField.of("slot", "36"), item), null)
		);
	}

	@Test
	void roundTripsEveryPacketAndCount() throws JsonException {
		List<PacketMessage> messages = PacketLogFileUtilTest.messages();
		Map<String, PacketStats> stats = Map.of("minecraft:system_chat", new PacketStats(40, 0), "minecraft:keep_alive", new PacketStats(9, 9));
		String json = PacketLogFileUtil.write(new SavedLog("play.demo.net", 2000L, messages, stats));
		assertEquals(messages.size() + 2, json.strip().split("\n").length);
		SavedLog back = PacketLogFileUtil.read(json);
		assertEquals("play.demo.net", back.server());
		assertEquals(2000L, back.saved());
		assertEquals(messages, back.messages());
		assertEquals(stats, back.stats());
	}

	@Test
	void readsBareListsAndCountsThem() throws JsonException {
		String json = PacketLogFileUtil.write(new SavedLog(null, 0, PacketLogFileUtilTest.messages(), Map.of()));
		String list = json.substring(json.indexOf('['), json.lastIndexOf(']') + 1);
		SavedLog back = PacketLogFileUtil.read(list);
		assertNull(back.server());
		assertEquals(4, back.messages().size());
		assertEquals(new PacketStats(0, 1), back.stats().get("minecraft:set_creative_mode_slot"));
		assertThrows(JsonException.class, () -> PacketLogFileUtil.read("{\"hello\":1}"));
		assertThrows(JsonException.class, () -> PacketLogFileUtil.read("[{\"time\":1}]"));
	}

	@Test
	void writesReadableText() {
		String text = PacketLogFileUtil.text(new SavedLog("play.demo.net", 0, PacketLogFileUtilTest.messages(), Map.of()));
		assertTrue(text.startsWith("Packet log, server play.demo.net, 4 packets"));
		assertTrue(text.contains(" IN    minecraft:system_chat\n    content = Hello"));
		assertTrue(text.contains(" OUT minecraft:set_creative_mode_slot\n    slot = 36\n    item = minecraft:stick\n      count = 3"));
		assertEquals("play.demo.net_25565_" , PacketLogFileUtil.fileName("play.demo.net:25565", 0).substring(0, 20));
		assertTrue(PacketLogFileUtil.fileName(null, 0).startsWith("singleplayer_"));
		assertEquals("a_b", PacketLogFileUtil.clean(" a/b "));
	}

	@Test
	void storesAndReloadsLogs() throws IOException, JsonException {
		PacketLog log = new PacketLog(Set.of());
		for (PacketMessage message : PacketLogFileUtilTest.messages()) {
			log.add(message);
		}
		PacketLogStore store = new PacketLogStore(this.dir);
		assertTrue(store.list().isEmpty());
		String name = store.save("demo run", log.snapshot("play.demo.net", 5L, new PacketRate(false)));
		assertEquals(List.of("demo_run"), store.list());
		PacketLog view = new PacketLog(Set.of());
		view.load(store.load(name));
		assertEquals(log.messages(), view.messages());
		assertEquals(log.entries(), view.entries());
		Path text = store.exportText(name, log.snapshot(null, 5L, new PacketRate(false)));
		assertTrue(Files.readString(text).contains("demo:ping"));
		assertFalse(store.list().contains(text.getFileName().toString()));
	}
}
