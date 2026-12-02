package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.Deposit;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.OreKind;
import com.nick22985.forensics.api.OreKinds;
import com.nick22985.forensics.api.OreOrder;
import com.nick22985.forensics.api.RatioPeriod;
import com.nick22985.forensics.api.RatioTally;
import com.nick22985.forensics.api.source.SumRow;
import com.nick22985.lib.platform.BlockPos;
import com.nick22985.lib.platform.Position;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class OreUtil {
	private OreUtil() {
	}

	public static List<Deposit> group(List<Edit> edits, OreKinds kinds) {
		Map<BlockPos, Integer> index = new HashMap<>();
		List<Edit> ores = new ArrayList<>();
		List<OreKind> oreKinds = new ArrayList<>();
		for (Edit edit : edits) {
			if (edit.action() != Action.DESTROYED) {
				continue;
			}
			OreKind kind = kinds.kind(edit.block());
			if (kind == null || index.containsKey(edit.pos())) {
				continue;
			}
			index.put(edit.pos(), ores.size());
			ores.add(edit);
			oreKinds.add(kind);
		}
		int[] parent = new int[ores.size()];
		for (int i = 0; i < parent.length; i++) {
			parent[i] = i;
		}
		for (int i = 0; i < ores.size(); i++) {
			BlockPos pos = ores.get(i).pos();
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					for (int dz = -1; dz <= 1; dz++) {
						Integer other = index.get(new BlockPos(pos.x() + dx, pos.y() + dy, pos.z() + dz));
						if (other != null && other != i && oreKinds.get(other) == oreKinds.get(i)) {
							union(parent, i, other);
						}
					}
				}
			}
		}
		Map<Integer, List<Edit>> groups = new LinkedHashMap<>();
		for (int i = 0; i < ores.size(); i++) {
			groups.computeIfAbsent(find(parent, i), key -> new ArrayList<>()).add(ores.get(i));
		}
		List<Deposit> out = new ArrayList<>();
		for (Map.Entry<Integer, List<Edit>> group : groups.entrySet()) {
			out.add(deposit(oreKinds.get(group.getKey()), group.getValue()));
		}
		return out;
	}

	public static List<Deposit> number(List<Deposit> deposits, OreOrder order) {
		List<Deposit> sorted = new ArrayList<>(deposits);
		Comparator<Deposit> byTime = Comparator.comparing(Deposit::first);
		sorted.sort(order == OreOrder.TIME ? byTime : Comparator.comparingInt((Deposit deposit) -> deposit.kind().priority()).thenComparing(byTime));
		List<Deposit> out = new ArrayList<>(sorted.size());
		for (int i = 0; i < sorted.size(); i++) {
			out.add(sorted.get(i).numbered(i + 1));
		}
		return List.copyOf(out);
	}

	public static List<RatioPeriod> periods(List<Deposit> deposits, Duration gap, int minDeposits) {
		List<Deposit> sorted = new ArrayList<>(deposits);
		sorted.sort(Comparator.comparing(Deposit::first));
		List<RatioPeriod> out = new ArrayList<>();
		List<Deposit> current = new ArrayList<>();
		for (Deposit deposit : sorted) {
			if (!current.isEmpty() && Duration.between(current.get(current.size() - 1).last(), deposit.first()).compareTo(gap) > 0) {
				close(out, current, minDeposits);
				current = new ArrayList<>();
			}
			current.add(deposit);
		}
		close(out, current, minDeposits);
		return out;
	}

	public static List<Deposit> mined(List<Deposit> deposits, String player, List<String> oreBlocks) {
		List<Deposit> out = new ArrayList<>();
		for (Deposit deposit : deposits) {
			if (!deposit.minedBy(player)) {
				continue;
			}
			for (String block : oreBlocks) {
				if (deposit.kind().blocks().contains(block)) {
					out.add(deposit);
					break;
				}
			}
		}
		return out;
	}

	public static RatioTally tally(List<SumRow> rows, List<String> hostBlocks, List<String> oreBlocks) {
		int host = 0;
		int ore = 0;
		for (SumRow row : rows) {
			String id = row.block().id();
			if (hostBlocks.contains(id)) {
				host += row.destroyed();
			} else if (oreBlocks.contains(id)) {
				ore += row.destroyed();
			}
		}
		return new RatioTally(host, ore);
	}

	private static void close(List<RatioPeriod> out, List<Deposit> current, int minDeposits) {
		if (current.size() < minDeposits || current.isEmpty()) {
			return;
		}
		Deposit last = current.get(0);
		for (Deposit deposit : current) {
			if (deposit.last().isAfter(last.last())) {
				last = deposit;
			}
		}
		out.add(new RatioPeriod(current.get(0).first(), last.last(), List.copyOf(current)));
	}

	private static Deposit deposit(OreKind kind, List<Edit> edits) {
		List<Edit> sorted = new ArrayList<>(edits);
		sorted.sort(Comparator.comparing(Edit::time));
		Set<String> players = new LinkedHashSet<>();
		Edit top = sorted.get(0);
		for (Edit edit : sorted) {
			players.add(edit.player());
			if (edit.pos().y() > top.pos().y()) {
				top = edit;
			}
		}
		Position label = new Position(top.pos().x() + 0.5, top.pos().y() + 1.5, top.pos().z() + 0.5);
		return new Deposit(kind, List.copyOf(sorted), sorted.get(0).time(), sorted.get(sorted.size() - 1).time(), List.copyOf(players), label, 0);
	}

	private static int find(int[] parent, int i) {
		while (parent[i] != i) {
			parent[i] = parent[parent[i]];
			i = parent[i];
		}
		return i;
	}

	private static void union(int[] parent, int a, int b) {
		int ra = find(parent, a);
		int rb = find(parent, b);
		if (ra != rb) {
			parent[Math.max(ra, rb)] = Math.min(ra, rb);
		}
	}

	public static String ratio(RatioTally tally) {
		return tally.ore() == 0 ? "-" : String.format(Locale.ROOT, "%.1f:1", tally.ratio());
	}
}
