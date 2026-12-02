package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.Deposit;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.Insight;
import com.nick22985.lib.platform.BlockPos;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class InsightUtil {
	public static final int MIN_RUN = 8;
	public static final int BEELINE_STEPS = 12;
	public static final int MIN_BEELINE_STEPS = 4;
	public static final double MAX_STEP = 8;
	private static final double MIN_RUN_HOURS = 1D / 60D;
	private static final double SECONDS_PER_HOUR = 3600D;

	private InsightUtil() {
	}

	public static Insight insight(String player, List<Edit> edits, List<Deposit> deposits, Duration gap) {
		List<Deposit> mined = new ArrayList<>();
		Set<Edit> ore = new HashSet<>();
		for (Deposit deposit : deposits) {
			if (deposit.minedBy(player)) {
				mined.add(deposit);
			}
			ore.addAll(deposit.edits());
		}
		List<Edit> dug = new ArrayList<>();
		List<Edit> tunnel = new ArrayList<>();
		for (Edit edit : edits) {
			if (edit.action() != Action.DESTROYED || !edit.player().equalsIgnoreCase(player)) {
				continue;
			}
			dug.add(edit);
			if (!ore.contains(edit)) {
				tunnel.add(edit);
			}
		}
		dug.sort(Comparator.comparing(Edit::time));
		tunnel.sort(Comparator.comparing(Edit::time));
		double hours = hours(dug, gap);
		double perHour = hours > 0 ? mined.size() / hours : Insight.UNKNOWN;
		return new Insight(player, mined.size(), hours, perHour, tunnel.size(), straightness(runs(tunnel, gap)), beeline(tunnel, mined, gap));
	}

	public static double hours(List<Edit> sorted, Duration gap) {
		double hours = 0;
		Instant start = null;
		Instant last = null;
		for (Edit edit : sorted) {
			if (last != null && Duration.between(last, edit.time()).compareTo(gap) > 0) {
				hours += runHours(start, last);
				start = null;
			}
			if (start == null) {
				start = edit.time();
			}
			last = edit.time();
		}
		if (start != null) {
			hours += runHours(start, last);
		}
		return hours;
	}

	public static List<List<BlockPos>> runs(List<Edit> sorted, Duration gap) {
		List<List<BlockPos>> runs = new ArrayList<>();
		List<BlockPos> current = new ArrayList<>();
		Edit previous = null;
		for (Edit edit : sorted) {
			if (previous != null && (Duration.between(previous.time(), edit.time()).compareTo(gap) > 0 || !Objects.equals(previous.world(), edit.world())
				|| distance(previous.pos(), edit.pos()) > MAX_STEP)) {
				runs.add(current);
				current = new ArrayList<>();
			}
			current.add(edit.pos());
			previous = edit;
		}
		if (!current.isEmpty()) {
			runs.add(current);
		}
		return runs;
	}

	public static double straightness(List<List<BlockPos>> runs) {
		double travelled = 0;
		double direct = 0;
		for (List<BlockPos> run : runs) {
			if (run.size() < MIN_RUN) {
				continue;
			}
			double path = 0;
			for (int i = 1; i < run.size(); i++) {
				path += distance(run.get(i - 1), run.get(i));
			}
			if (path <= 0) {
				continue;
			}
			travelled += path;
			direct += distance(run.get(0), run.get(run.size() - 1));
		}
		return travelled > 0 ? Math.min(1, direct / travelled) : Insight.UNKNOWN;
	}

	public static double beeline(List<Edit> tunnel, List<Deposit> deposits, Duration gap) {
		int toward = 0;
		int steps = 0;
		for (Deposit deposit : deposits) {
			Edit target = deposit.firstEdit();
			List<BlockPos> approach = new ArrayList<>();
			for (Edit edit : tunnel) {
				if (edit.time().isAfter(target.time())) {
					break;
				}
				if (Objects.equals(edit.world(), target.world()) && Duration.between(edit.time(), target.time()).compareTo(gap) <= 0) {
					approach.add(edit.pos());
				}
			}
			if (approach.size() > BEELINE_STEPS) {
				approach = approach.subList(approach.size() - BEELINE_STEPS, approach.size());
			}
			if (approach.size() < MIN_BEELINE_STEPS) {
				continue;
			}
			for (int i = 1; i < approach.size(); i++) {
				double before = distance(approach.get(i - 1), target.pos());
				double after = distance(approach.get(i), target.pos());
				if (after == before) {
					continue;
				}
				steps++;
				if (after < before) {
					toward++;
				}
			}
		}
		return steps > 0 ? (double) toward / steps : Insight.UNKNOWN;
	}

	public static String rate(double value) {
		return value < 0 ? "?" : String.format(Locale.ROOT, "%.1f", value);
	}

	public static String percent(double value) {
		return value < 0 ? "?" : Math.round(value * 100) + "%";
	}

	private static double runHours(Instant start, Instant end) {
		return Math.max(MIN_RUN_HOURS, Duration.between(start, end).toMillis() / 1000D / SECONDS_PER_HOUR);
	}

	private static double distance(BlockPos a, BlockPos b) {
		double dx = a.x() - b.x();
		double dy = a.y() - b.y();
		double dz = a.z() - b.z();
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}
}
