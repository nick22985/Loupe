package com.nick22985.packettools.packets.rate;

import com.nick22985.lib.platform.PacketMessage;
import com.nick22985.packettools.packets.PacketStats;
import com.nick22985.packettools.packets.util.PacketRateUtil;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
public final class PacketRate {
	public static final int KEEP_SECONDS = 600;
	public static final long CONTEXT_MS = 2000L;
	private static final int KEEP_EVENTS = 200;
	private static final int KEEP_GC = 64;
	private static final int CULPRITS = 10;
	private static final long FREEZE_MS = 300L;
	private static final long STALL_MS = 1500L;
	private static final long SLOW_MS = 1500L;
	private static final int FLOOD_MIN = 300;
	private static final int FLOOD_FACTOR = 4;
	private static final int BASELINE_SECONDS = 30;
	private static final int SETTLE_SECONDS = 15;
	private static final int TPS_SAMPLES = 5;
	private static final String TIME_PACKET = "minecraft:set_time";

	private final boolean live;
	private final ArrayDeque<RateSecond> seconds = new ArrayDeque<>();
	private final List<LagEvent> events = new ArrayList<>();
	private final ArrayDeque<long[]> pauses = new ArrayDeque<>();
	private final ArrayDeque<Long> intervals = new ArrayDeque<>();
	private Map<String, PacketStats> types = new HashMap<>();
	private long current = -1;
	private int incoming;
	private int outgoing;
	private long joined = -1;
	private long lastIncoming;
	private long lastTime;
	private long lastTick;
	private boolean stalled;
	private long version;

	public PacketRate(boolean live) {
		this.live = live;
	}

	public synchronized void add(PacketMessage message) {
		if (!this.live || message.bundleHeader()) {
			return;
		}
		long time = message.time();
		this.roll(time);
		if (message.incoming()) {
			this.incoming++;
		} else {
			this.outgoing++;
		}
		this.types.merge(message.name(), PacketStats.EMPTY.with(message), (current, added) -> current.with(message));
		if (message.incoming()) {
			this.arrived(message.name(), time);
		}
	}

	private void arrived(String name, long time) {
		if (this.lastIncoming > 0 && time - this.lastIncoming >= STALL_MS) {
			this.record(LagEvent.of(LagKind.STALL, this.lastIncoming, time, time - this.lastIncoming));
			this.stalled = true;
		}
		this.lastIncoming = time;
		if (!TIME_PACKET.equals(name)) {
			return;
		}
		if (this.lastTime > 0) {
			long interval = time - this.lastTime;
			this.intervals.addLast(interval);
			while (this.intervals.size() > TPS_SAMPLES) {
				this.intervals.removeFirst();
			}
			if (interval >= SLOW_MS && !this.stalled) {
				this.record(LagEvent.of(LagKind.SLOW, this.lastTime, time, interval));
			}
		}
		this.stalled = false;
		this.lastTime = time;
	}

	public synchronized void tick(boolean inWorld, boolean paused, long now) {
		if (!this.live) {
			return;
		}
		if (!inWorld) {
			this.lastIncoming = 0;
			this.lastTime = 0;
			this.lastTick = 0;
			this.joined = -1;
			this.intervals.clear();
			return;
		}
		if (this.joined < 0) {
			this.joined = now / 1000L;
		}
		if (paused) {
			this.lastIncoming = 0;
			this.lastTime = 0;
			this.lastTick = 0;
		} else {
			if (this.lastTick > 0 && now - this.lastTick >= FREEZE_MS) {
				this.record(LagEvent.of(LagKind.FREEZE, this.lastTick, now, now - this.lastTick));
			}
			this.lastTick = now;
		}
		this.roll(now);
	}

	public synchronized void gc(long start, long duration) {
		this.pauses.addLast(new long[] {start, start + duration});
		while (this.pauses.size() > KEEP_GC) {
			this.pauses.removeFirst();
		}
	}

	private void roll(long time) {
		long second = time / 1000L;
		if (this.current < 0) {
			this.current = second;
			return;
		}
		if (second <= this.current) {
			return;
		}
		RateSecond closed = new RateSecond(this.current, this.incoming, this.outgoing, this.tps(this.current * 1000L + 1000L), this.types);
		this.seconds.addLast(closed);
		while (this.seconds.peekFirst().second() <= closed.second() - KEEP_SECONDS) {
			this.seconds.removeFirst();
		}
		this.incoming = 0;
		this.outgoing = 0;
		this.types = new HashMap<>();
		this.current = second;
		this.flood(closed);
		this.settle(time);
		this.version++;
	}

	private void flood(RateSecond closed) {
		if (this.joined < 0 || closed.second() - this.joined < SETTLE_SECONDS) {
			return;
		}
		int total = closed.total();
		double baseline = PacketRateUtil.median(this.seconds, closed.second(), BASELINE_SECONDS);
		if (total < FLOOD_MIN || total < baseline * FLOOD_FACTOR) {
			return;
		}
		int last = this.events.size() - 1;
		for (int i = last; i >= 0; i--) {
			LagEvent event = this.events.get(i);
			if (event.kind() == LagKind.FLOOD && event.end() == closed.start() && !event.settled()) {
				this.events.set(i, new LagEvent(LagKind.FLOOD, event.start(), closed.start() + 1000L, Math.max(event.value(), total), 0, List.of(), false));
				return;
			}
		}
		this.record(LagEvent.of(LagKind.FLOOD, closed.start(), closed.start() + 1000L, total));
	}

	private boolean record(LagEvent event) {
		if (event.kind() == LagKind.FREEZE) {
			this.events.removeIf(other -> !other.settled() && (other.kind() == LagKind.STALL || other.kind() == LagKind.SLOW) && this.explained(event, other));
		} else if (event.kind() != LagKind.FLOOD) {
			for (LagEvent other : this.events) {
				if (other.kind() == LagKind.FREEZE && this.explained(other, event)) {
					return false;
				}
			}
		}
		this.events.add(event);
		while (this.events.size() > KEEP_EVENTS) {
			this.events.remove(0);
		}
		this.version++;
		return true;
	}

	private boolean explained(LagEvent freeze, LagEvent other) {
		return PacketRateUtil.overlap(freeze.start(), freeze.end(), other.start(), other.end()) * 2 >= freeze.duration();
	}

	private void settle(long now) {
		for (int i = 0; i < this.events.size(); i++) {
			LagEvent event = this.events.get(i);
			if (!event.settled() && event.end() + CONTEXT_MS <= now) {
				this.events.set(i, this.detail(event, true));
			}
		}
	}

	private LagEvent detail(LagEvent event, boolean settled) {
		long gc = 0;
		for (long[] pause : this.pauses) {
			gc += PacketRateUtil.overlap(pause[0], pause[1], event.start(), event.end());
		}
		List<LagCulprit> culprits = PacketRateUtil.culprits(this.seconds, event.start() - CONTEXT_MS, event.end() + CONTEXT_MS, CULPRITS);
		return event.with(gc, culprits, settled);
	}

	private float tps(long now) {
		return PacketRateUtil.tps(this.intervals, this.lastTime > 0 ? now - this.lastTime : 0);
	}

	public synchronized List<RateSecond> seconds() {
		return new ArrayList<>(this.seconds);
	}

	public synchronized List<LagEvent> events() {
		List<LagEvent> events = new ArrayList<>(this.events.size());
		for (LagEvent event : this.events) {
			events.add(event.settled() ? event : this.detail(event, false));
		}
		return events;
	}

	public synchronized LagEvent latest(long since) {
		for (int i = this.events.size() - 1; i >= 0; i--) {
			LagEvent event = this.events.get(i);
			if (event.end() >= since) {
				return event;
			}
		}
		return null;
	}

	public synchronized long end() {
		return this.current < 0 ? System.currentTimeMillis() / 1000L : this.current;
	}

	public synchronized RateSummary summary() {
		if (this.current < 0) {
			return RateSummary.EMPTY;
		}
		int secondIn = 0;
		int secondOut = 0;
		int minuteIn = 0;
		int minuteOut = 0;
		int peak = 0;
		long peakTime = 0;
		float tps = -1;
		for (RateSecond second : this.seconds) {
			if (second.second() == this.current - 1) {
				secondIn = second.incoming();
				secondOut = second.outgoing();
			}
			if (second.second() >= this.current - 60) {
				minuteIn += second.incoming();
				minuteOut += second.outgoing();
			}
			if (second.total() > peak) {
				peak = second.total();
				peakTime = second.start();
			}
			tps = second.tps();
		}
		if (this.live) {
			tps = this.tps(System.currentTimeMillis());
		}
		return new RateSummary(secondIn, secondOut, minuteIn, minuteOut, peak, peakTime, tps, this.events.size());
	}

	public synchronized void load(List<RateSecond> seconds, List<LagEvent> events) {
		this.seconds.clear();
		this.seconds.addAll(seconds);
		this.events.clear();
		this.events.addAll(events);
		this.current = seconds.isEmpty() ? -1 : seconds.get(seconds.size() - 1).second() + 1;
		this.version++;
	}

	public synchronized void clear() {
		this.seconds.clear();
		this.events.clear();
		this.types = new HashMap<>();
		this.incoming = 0;
		this.outgoing = 0;
		this.version++;
	}

	public synchronized long version() {
		return this.version;
	}
}
