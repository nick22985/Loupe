package com.nick22985.packettools.packets.util;

import com.nick22985.packettools.packets.PacketStats;
import com.nick22985.packettools.packets.rate.LagCulprit;
import com.nick22985.packettools.packets.rate.LagEvent;
import com.nick22985.packettools.packets.rate.LagKind;
import com.nick22985.packettools.packets.rate.RateSecond;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
public final class PacketRateUtil {
	private static final long SECOND = 1000L;
	private static final long USUAL_WINDOW = 60_000L;
	private static final float TICKS = 20.0F;

	private PacketRateUtil() {
	}

	public static List<LagCulprit> culprits(Collection<RateSecond> seconds, long from, long to, int limit) {
		Map<String, PacketStats> window = new HashMap<>();
		Map<String, Integer> before = new HashMap<>();
		int windowSeconds = 0;
		int beforeSeconds = 0;
		for (RateSecond second : seconds) {
			long start = second.start();
			if (start < to && start + SECOND > from) {
				windowSeconds++;
				for (Map.Entry<String, PacketStats> entry : second.types().entrySet()) {
					window.merge(entry.getKey(), entry.getValue(), (current, added) -> new PacketStats(current.incoming() + added.incoming(), current.outgoing() + added.outgoing()));
				}
			} else if (start + SECOND <= from && start >= from - USUAL_WINDOW) {
				beforeSeconds++;
				for (Map.Entry<String, PacketStats> entry : second.types().entrySet()) {
					before.merge(entry.getKey(), entry.getValue().total(), Integer::sum);
				}
			}
		}
		List<LagCulprit> culprits = new ArrayList<>();
		for (Map.Entry<String, PacketStats> entry : window.entrySet()) {
			double usual = beforeSeconds == 0 ? -1 : before.getOrDefault(entry.getKey(), 0) * (double) windowSeconds / beforeSeconds;
			culprits.add(new LagCulprit(entry.getKey(), entry.getValue().incoming(), entry.getValue().outgoing(), usual));
		}
		culprits.sort(Comparator.comparingDouble(LagCulprit::excess).reversed().thenComparing(Comparator.comparingInt(LagCulprit::total).reversed()).thenComparing(LagCulprit::name));
		return limit > 0 && culprits.size() > limit ? new ArrayList<>(culprits.subList(0, limit)) : culprits;
	}

	public static List<Map.Entry<String, PacketStats>> top(Map<String, PacketStats> types, int limit) {
		List<Map.Entry<String, PacketStats>> entries = new ArrayList<>(types.entrySet());
		entries.sort(Comparator.comparingInt((Map.Entry<String, PacketStats> entry) -> entry.getValue().total()).reversed().thenComparing(Map.Entry::getKey));
		return limit > 0 && entries.size() > limit ? new ArrayList<>(entries.subList(0, limit)) : entries;
	}

	public static double median(Collection<RateSecond> seconds, long before, int span) {
		List<Integer> totals = new ArrayList<>();
		for (RateSecond second : seconds) {
			if (second.second() < before && second.second() >= before - span) {
				totals.add(second.total());
			}
		}
		while (totals.size() < span) {
			totals.add(0);
		}
		totals.sort(Integer::compare);
		return totals.get(totals.size() / 2);
	}

	public static float tps(Collection<Long> intervals, long open) {
		if (intervals.size() < 2) {
			return -1;
		}
		long sum = 0;
		for (long interval : intervals) {
			sum += interval;
		}
		float tps = TICKS * SECOND * intervals.size() / Math.max(1L, sum);
		if (open > sum / intervals.size()) {
			tps = Math.min(tps, TICKS * SECOND / open);
		}
		return Math.min(TICKS, tps);
	}

	public static long overlap(long start, long end, long from, long to) {
		return Math.max(0L, Math.min(end, to) - Math.max(start, from));
	}

	public static String count(long value) {
		if (value >= 1_000_000) {
			return String.format(Locale.ROOT, "%.1fM", value / 1_000_000.0);
		}
		if (value >= 10_000) {
			return String.format(Locale.ROOT, "%.0fk", value / 1000.0);
		}
		if (value >= 1000) {
			return String.format(Locale.ROOT, "%.1fk", value / 1000.0);
		}
		return Long.toString(value);
	}

	public static String duration(long millis) {
		return millis < SECOND ? millis + " ms" : String.format(Locale.ROOT, "%.1f s", millis / (double) SECOND);
	}

	public static String tps(float tps) {
		return tps < 0 ? "-" : String.format(Locale.ROOT, "%.1f", tps);
	}

	public static float slowTps(LagEvent event) {
		return TICKS * SECOND / Math.max(1L, event.value());
	}

	public static String usual(LagCulprit culprit) {
		if (!culprit.known()) {
			return "-";
		}
		return culprit.usual() < 10 ? String.format(Locale.ROOT, "%.1f", culprit.usual()) : PacketRateUtil.count(Math.round(culprit.usual()));
	}

	public static String ratio(LagCulprit culprit) {
		if (!culprit.known()) {
			return "";
		}
		if (culprit.usual() < 0.5) {
			return culprit.total() > 0 ? "new" : "";
		}
		return String.format(Locale.ROOT, "x%.1f", culprit.ratio());
	}

	public static String value(LagEvent event) {
		return switch (event.kind()) {
			case FREEZE, STALL -> PacketRateUtil.duration(event.value());
			case SLOW -> "~" + PacketRateUtil.tps(PacketRateUtil.slowTps(event)) + " TPS";
			case FLOOD -> PacketRateUtil.count(event.value()) + "/s";
		};
	}

	public static boolean gcCaused(LagEvent event) {
		return event.kind() != LagKind.FLOOD && event.gc() > 0 && event.gc() * 2 >= event.duration();
	}

	public static LagCulprit blame(LagEvent event) {
		for (LagCulprit culprit : event.culprits()) {
			if (PacketRateUtil.unusual(culprit)) {
				return culprit;
			}
		}
		return null;
	}

	public static String offset(long millis) {
		return String.format(Locale.ROOT, "%+.3f s", millis / (double) SECOND);
	}

	public static String megabytes(long bytes) {
		return bytes / (1024L * 1024L) + " MB";
	}

	public static String cell(String text) {
		return text.replace("|", "\\|").replace('\n', ' ').replace('\r', ' ');
	}

	public static boolean unusual(LagCulprit culprit) {
		return culprit.known() && culprit.total() >= 5 && culprit.total() >= culprit.usual() * 3;
	}

	public static String describe(LagEvent event) {
		String detail = switch (event.kind()) {
			case FREEZE -> "Client froze for " + PacketRateUtil.duration(event.value());
			case STALL -> "Nothing received for " + PacketRateUtil.duration(event.value());
			case SLOW -> "Server ticked slowly, 20 ticks took " + PacketRateUtil.duration(event.value()) + " (~" + PacketRateUtil.tps(PacketRateUtil.slowTps(event)) + " TPS)";
			case FLOOD -> "Packet flood, peak " + PacketRateUtil.count(event.value()) + "/s over " + PacketRateUtil.duration(event.duration());
		};
		return event.gc() > 0 ? detail + ", " + PacketRateUtil.duration(event.gc()) + " of garbage collection" : detail;
	}

	public static String display(LagKind kind) {
		return switch (kind) {
			case FREEZE -> "Client freeze";
			case STALL -> "Server stall";
			case SLOW -> "Slow server";
			case FLOOD -> "Packet flood";
		};
	}
}
