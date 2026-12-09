package com.nick22985.packettools.packets.rate;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.platform.PacketBundle;
import com.nick22985.lib.platform.PacketMessage;
import com.nick22985.packettools.packets.PacketStats;
import com.nick22985.packettools.packets.SavedLog;
import com.nick22985.packettools.packets.util.PacketLogFileUtil;
import com.nick22985.packettools.packets.util.PacketRateUtil;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
class PacketRateTest {
	private static final long T = 1_000_000_000L;
	private static final long STEP = 50L;
	private static final String MOVE = "minecraft:move_entity_pos";
	private static final String CHUNK = "minecraft:level_chunk_with_light";
	private static final String TIME = "minecraft:set_time";

	private static PacketMessage in(long time, String name) {
		return new PacketMessage(time, true, name, List.of(), null);
	}

	private static void play(PacketRate rate, long from, long to, int perSecond, String name, long clock) {
		for (long time = from; time < to; time += STEP) {
			rate.tick(true, false, time);
			if (clock < 0) {
				continue;
			}
			if (clock > 0 && (time - from) % clock == 0) {
				rate.add(PacketRateTest.in(time, TIME));
			}
			for (int i = 0; i < perSecond * STEP / 1000; i++) {
				rate.add(PacketRateTest.in(time, name));
			}
		}
	}

	private static List<LagEvent> kinds(PacketRate rate, LagKind kind) {
		return rate.events().stream().filter(event -> event.kind() == kind).toList();
	}

	@Test
	void countsSecondsAndMinute() {
		PacketRate rate = new PacketRate(true);
		PacketRateTest.play(rate, T, T + 10_000, 40, MOVE, 1000);
		rate.add(new PacketMessage(T + 9_990, true, "minecraft:bundle", List.of(), new PacketBundle(1, PacketBundle.HEADER, 2)));
		rate.add(new PacketMessage(T + 9_990, false, "minecraft:move_player_pos", List.of(), null));
		rate.tick(true, false, T + 10_000);
		RateSummary summary = rate.summary();
		assertEquals(41, summary.secondIn());
		assertEquals(1, summary.secondOut());
		assertEquals(41 * 10, summary.minuteIn());
		assertEquals(42, summary.peak());
		RateSecond last = rate.seconds().get(rate.seconds().size() - 1);
		assertEquals(20.0F, last.tps());
		assertEquals(new PacketStats(40, 0), last.types().get(MOVE));
		assertTrue(rate.events().isEmpty());
	}

	@Test
	void findsAServerStallAndWhatCameAfter() {
		PacketRate rate = new PacketRate(true);
		PacketRateTest.play(rate, T, T + 20_000, 20, MOVE, 1000);
		PacketRateTest.play(rate, T + 20_000, T + 23_000, 0, MOVE, -1);
		rate.tick(true, false, T + 23_000);
		for (int i = 0; i < 200; i++) {
			rate.add(PacketRateTest.in(T + 23_000, CHUNK));
		}
		PacketRateTest.play(rate, T + 23_050, T + 30_000, 20, MOVE, 1000);
		assertEquals(1, rate.events().size());
		LagEvent stall = rate.events().get(0);
		assertEquals(LagKind.STALL, stall.kind());
		assertEquals(T + 19_950, stall.start());
		assertEquals(3_050, stall.value());
		assertTrue(stall.settled());
		LagCulprit top = stall.culprits().get(0);
		assertEquals(CHUNK, top.name());
		assertEquals(200, top.incoming());
		assertTrue(PacketRateUtil.unusual(top));
		assertEquals("new", PacketRateUtil.ratio(top));
	}

	@Test
	void aClientFreezeSwallowsTheStallItCaused() {
		PacketRate rate = new PacketRate(true);
		PacketRateTest.play(rate, T, T + 20_000, 20, MOVE, 1000);
		rate.gc(T + 19_960, 2_000);
		PacketRateTest.play(rate, T + 22_000, T + 30_000, 20, MOVE, 1000);
		List<LagEvent> events = rate.events();
		assertEquals(1, events.size());
		assertEquals(LagKind.FREEZE, events.get(0).kind());
		assertEquals(2_050, events.get(0).value());
		assertEquals(2_000, events.get(0).gc());
	}

	@Test
	void aFreezeAfterTheStallStillReplacesIt() {
		PacketRate rate = new PacketRate(true);
		PacketRateTest.play(rate, T, T + 20_000, 20, MOVE, 1000);
		rate.add(PacketRateTest.in(T + 22_000, MOVE));
		assertEquals(LagKind.STALL, rate.events().get(0).kind());
		rate.tick(true, false, T + 22_000);
		assertEquals(List.of(LagKind.FREEZE), rate.events().stream().map(LagEvent::kind).toList());
	}

	@Test
	void pausingIsNotLag() {
		PacketRate rate = new PacketRate(true);
		PacketRateTest.play(rate, T, T + 20_000, 20, MOVE, 1000);
		for (long time = T + 20_000; time < T + 30_000; time += STEP) {
			rate.tick(true, true, time);
		}
		PacketRateTest.play(rate, T + 30_000, T + 40_000, 20, MOVE, 1000);
		assertTrue(rate.events().isEmpty());
	}

	@Test
	void findsASlowServer() {
		PacketRate rate = new PacketRate(true);
		PacketRateTest.play(rate, T, T + 20_000, 20, MOVE, 1000);
		PacketRateTest.play(rate, T + 20_000, T + 22_000, 20, MOVE, 0);
		PacketRateTest.play(rate, T + 22_000, T + 30_000, 20, MOVE, 1000);
		List<LagEvent> slow = PacketRateTest.kinds(rate, LagKind.SLOW);
		assertEquals(1, slow.size());
		assertEquals(3_000, slow.get(0).value());
		assertEquals("6.7", PacketRateUtil.tps(PacketRateUtil.slowTps(slow.get(0))));
		assertEquals(1, rate.events().size());
	}

	@Test
	void findsAFloodButNotWhileJoining() {
		PacketRate rate = new PacketRate(true);
		PacketRateTest.play(rate, T, T + 1_000, 1000, CHUNK, 1000);
		PacketRateTest.play(rate, T + 1_000, T + 30_000, 20, MOVE, 1000);
		PacketRateTest.play(rate, T + 30_000, T + 32_000, 600, CHUNK, 1000);
		PacketRateTest.play(rate, T + 32_000, T + 40_000, 20, MOVE, 1000);
		List<LagEvent> events = rate.events();
		assertEquals(1, events.size());
		LagEvent flood = events.get(0);
		assertEquals(LagKind.FLOOD, flood.kind());
		assertEquals(T + 30_000, flood.start());
		assertEquals(T + 32_000, flood.end());
		assertEquals(601, flood.value());
		assertEquals(CHUNK, flood.culprits().get(0).name());
		assertFalse(flood.culprits().stream().filter(culprit -> culprit.name().equals(MOVE)).anyMatch(PacketRateUtil::unusual));
	}

	@Test
	void savedLogsKeepTheRateAndLag() throws JsonException {
		PacketRate rate = new PacketRate(true);
		PacketRateTest.play(rate, T, T + 20_000, 20, MOVE, 1000);
		rate.gc(T + 19_960, 2_000);
		PacketRateTest.play(rate, T + 22_000, T + 30_000, 20, MOVE, 1000);
		SavedLog back = PacketLogFileUtil.read(PacketLogFileUtil.write(new SavedLog("play.demo.net", T, List.of(), Map.of(), rate.seconds(), rate.events())));
		assertEquals(rate.seconds(), back.seconds());
		assertEquals(rate.events(), back.lag());
		PacketRate view = new PacketRate(false);
		view.load(back.seconds(), back.lag());
		assertEquals(rate.summary().peak(), view.summary().peak());
		assertTrue(PacketLogFileUtil.text(back).contains("Client freeze"));
	}
}
