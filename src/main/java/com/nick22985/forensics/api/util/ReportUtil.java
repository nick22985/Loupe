package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.Annotation;
import com.nick22985.forensics.api.Deposit;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.Report;
import com.nick22985.forensics.api.TimePrecision;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ReportUtil {
	public static final String MARKDOWN = "report.md";
	public static final String CSV = "edits.csv";
	public static final String SCREENSHOT = "screenshot.png";
	public static final int TIMELINE_LIMIT = 1000;
	private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

	private ReportUtil() {
	}

	public static String markdown(Report report) {
		StringBuilder out = new StringBuilder();
		List<Edit> edits = sorted(report.edits());
		out.append("# Forensics report: ").append(cell(report.name())).append("\n\n");
		out.append("| | |\n|---|---|\n");
		out.append("| Server | ").append(cell(report.server())).append(" |\n");
		out.append("| Dimension | ").append(cell(report.dimension())).append(" |\n");
		out.append("| Generated | ").append(time(report.generated(), report.zone())).append(" |\n");
		out.append("| Time zone | ").append(report.zone().getId()).append(" |\n");
		out.append("| Edits | ").append(edits.size()).append(" |\n");
		out.append("| Players | ").append(players(edits).size()).append(" |\n");
		out.append("| Ore deposits | ").append(report.deposits().size()).append(" |\n");
		if (!edits.isEmpty()) {
			Instant first = edits.get(0).time();
			Instant last = edits.get(edits.size() - 1).time();
			out.append("| First edit | ").append(time(first, report.zone())).append(" |\n");
			out.append("| Last edit | ").append(time(last, report.zone())).append(" |\n");
			out.append("| Span | ").append(span(Duration.between(first, last))).append(" |\n");
		}
		out.append('\n');
		if (report.screenshot() != null) {
			out.append("![Screenshot](").append(report.screenshot()).append(")\n\n");
		}
		playerTable(out, edits, report.deposits(), report.zone());
		oreTables(out, report);
		notes(out, report);
		timeline(out, edits, report.zone());
		out.append("All edits are also in [").append(CSV).append("](").append(CSV).append(").\n");
		return out.toString();
	}

	public static Map<String, int[]> players(List<Edit> edits) {
		Map<String, int[]> players = new LinkedHashMap<>();
		for (Edit edit : sorted(edits)) {
			int[] counts = players.computeIfAbsent(edit.player(), name -> new int[4]);
			counts[0]++;
			if (edit.action() == Action.DESTROYED) {
				counts[1]++;
			} else if (edit.action() == Action.CREATED) {
				counts[2]++;
			} else if (edit.action() == Action.REPLACED) {
				counts[3]++;
			}
		}
		return players;
	}

	public static String span(Duration duration) {
		long seconds = duration.getSeconds();
		if (seconds < 60) {
			return seconds + "s";
		}
		long minutes = seconds / 60;
		if (minutes < 60) {
			return minutes + "m " + seconds % 60 + "s";
		}
		long hours = minutes / 60;
		if (hours < 48) {
			return hours + "h " + minutes % 60 + "m";
		}
		return hours / 24 + "d " + hours % 24 + "h";
	}

	public static String cell(String text) {
		if (text == null) {
			return "";
		}
		return text.replace("\\", "\\\\").replace("|", "\\|").replace("\r", " ").replace("\n", " ");
	}

	private static void playerTable(StringBuilder out, List<Edit> edits, List<Deposit> deposits, ZoneId zone) {
		if (edits.isEmpty()) {
			return;
		}
		out.append("## Players\n\n");
		out.append("| Player | Edits | Broken | Placed | Replaced | Ore deposits | First | Last |\n");
		out.append("|---|---:|---:|---:|---:|---:|---|---|\n");
		Map<String, Instant[]> spans = new LinkedHashMap<>();
		for (Edit edit : edits) {
			Instant[] span = spans.computeIfAbsent(edit.player(), name -> new Instant[] {edit.time(), edit.time()});
			span[1] = edit.time();
		}
		for (Map.Entry<String, int[]> entry : players(edits).entrySet()) {
			int[] counts = entry.getValue();
			int ores = 0;
			for (Deposit deposit : deposits) {
				if (deposit.minedBy(entry.getKey())) {
					ores++;
				}
			}
			Instant[] span = spans.get(entry.getKey());
			out.append("| ").append(cell(entry.getKey())).append(" | ").append(counts[0]).append(" | ").append(counts[1]).append(" | ").append(counts[2])
				.append(" | ").append(counts[3]).append(" | ").append(ores).append(" | ").append(time(span[0], zone)).append(" | ").append(time(span[1], zone)).append(" |\n");
		}
		out.append('\n');
	}

	private static void oreTables(StringBuilder out, Report report) {
		if (report.deposits().isEmpty()) {
			return;
		}
		out.append("## Ores\n\n| Ore | Deposits | Blocks |\n|---|---:|---:|\n");
		Map<String, int[]> kinds = new TreeMap<>();
		for (Deposit deposit : report.deposits()) {
			int[] counts = kinds.computeIfAbsent(deposit.kind().id(), id -> new int[2]);
			counts[0]++;
			counts[1] += deposit.size();
		}
		for (Map.Entry<String, int[]> entry : kinds.entrySet()) {
			out.append("| ").append(cell(entry.getKey())).append(" | ").append(entry.getValue()[0]).append(" | ").append(entry.getValue()[1]).append(" |\n");
		}
		out.append("\n### Deposits\n\n| # | Ore | Blocks | Position | Mined | Players |\n|---:|---|---:|---|---|---|\n");
		for (Deposit deposit : report.deposits()) {
			out.append("| ").append(deposit.number()).append(" | ").append(cell(deposit.kind().id())).append(" | ").append(deposit.size()).append(" | ")
				.append(EditTextUtil.coords(deposit.firstEdit().pos())).append(" | ").append(time(deposit.first(), report.zone())).append(" | ")
				.append(cell(String.join(", ", deposit.players()))).append(" |\n");
		}
		out.append('\n');
	}

	private static void notes(StringBuilder out, Report report) {
		if (report.annotations().isEmpty()) {
			return;
		}
		out.append("## Notes\n\n| Position | Note |\n|---|---|\n");
		for (Annotation annotation : report.annotations()) {
			out.append("| ").append(EditTextUtil.coords(annotation.pos())).append(" | ").append(cell(annotation.text())).append(" |\n");
		}
		out.append('\n');
	}

	private static void timeline(StringBuilder out, List<Edit> edits, ZoneId zone) {
		if (edits.isEmpty()) {
			return;
		}
		out.append("## Timeline\n\n| Time | Player | Action | Block | Position |\n|---|---|---|---|---|\n");
		int shown = Math.min(edits.size(), TIMELINE_LIMIT);
		for (int i = 0; i < shown; i++) {
			Edit edit = edits.get(i);
			out.append("| ").append(edit.precision() == TimePrecision.EXACT ? "" : "~").append(time(edit.time(), zone)).append(" | ").append(cell(edit.player())).append(" | ")
				.append(edit.action().name().toLowerCase(Locale.ROOT)).append(" | ").append(cell(EditTextUtil.block(edit))).append(" | ").append(EditTextUtil.coords(edit.pos())).append(" |\n");
		}
		if (shown < edits.size()) {
			out.append("\n").append(edits.size() - shown).append(" more edits are only in the CSV.\n");
		}
		out.append('\n');
	}

	private static List<Edit> sorted(List<Edit> edits) {
		List<Edit> sorted = new ArrayList<>(edits);
		sorted.sort((a, b) -> a.time().compareTo(b.time()));
		return sorted;
	}

	private static String time(Instant time, ZoneId zone) {
		return STAMP.format(time.atZone(zone));
	}
}
