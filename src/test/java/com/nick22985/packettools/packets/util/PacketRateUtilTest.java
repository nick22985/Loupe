package com.nick22985.packettools.packets.util;

import com.nick22985.packettools.packets.rate.LagCulprit;
import com.nick22985.packettools.packets.rate.LagEvent;
import com.nick22985.packettools.packets.rate.LagKind;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
class PacketRateUtilTest {
	@Test
	void valuesReadLikeTheKind() {
		assertEquals("2.1 s", PacketRateUtil.value(LagEvent.of(LagKind.FREEZE, 0, 2_100, 2_100)));
		assertEquals("~6.7 TPS", PacketRateUtil.value(LagEvent.of(LagKind.SLOW, 0, 3_000, 3_000)));
		assertEquals("1.2k/s", PacketRateUtil.value(LagEvent.of(LagKind.FLOOD, 0, 2_000, 1_200)));
	}

	@Test
	void garbageCollectionIsTheCauseOnlyWhenItTookMostOfTheEvent() {
		assertTrue(PacketRateUtil.gcCaused(new LagEvent(LagKind.FREEZE, 0, 1_000, 1_000, 600, List.of(), true)));
		assertFalse(PacketRateUtil.gcCaused(new LagEvent(LagKind.FREEZE, 0, 1_000, 1_000, 300, List.of(), true)));
		assertFalse(PacketRateUtil.gcCaused(new LagEvent(LagKind.FLOOD, 0, 1_000, 900, 900, List.of(), true)));
	}

	@Test
	void blamesTheFirstUnusualPacket() {
		LagCulprit usual = new LagCulprit("minecraft:move_entity_pos", 40, 0, 38);
		LagCulprit chunks = new LagCulprit("minecraft:level_chunk_with_light", 200, 0, 0);
		assertEquals(chunks, PacketRateUtil.blame(new LagEvent(LagKind.STALL, 0, 2_000, 2_000, 0, List.of(usual, chunks), true)));
		assertNull(PacketRateUtil.blame(new LagEvent(LagKind.STALL, 0, 2_000, 2_000, 0, List.of(usual), true)));
	}

	@Test
	void formatsReportCells() {
		assertEquals("+1.250 s", PacketRateUtil.offset(1_250));
		assertEquals("-0.040 s", PacketRateUtil.offset(-40));
		assertEquals("512 MB", PacketRateUtil.megabytes(512L * 1024 * 1024));
		assertEquals("a \\| b c", PacketRateUtil.cell("a | b\nc"));
	}
}
