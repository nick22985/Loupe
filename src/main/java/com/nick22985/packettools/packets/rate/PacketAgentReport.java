package com.nick22985.packettools.packets.rate;

import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.GameInfo;
import com.nick22985.lib.platform.PacketMessage;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.UiHost;
import com.nick22985.lib.util.JvmUtil;
import com.nick22985.lib.util.TextResolveUtil;
import com.nick22985.packettools.packets.PacketStats;
import com.nick22985.packettools.packets.SavedLog;
import com.nick22985.packettools.packets.util.PacketRateUtil;
import com.nick22985.packettools.packets.util.PacketViewUtil;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
public final class PacketAgentReport {
	private static final int GLOSSARY_LINES = 9;
	private static final int DETAILED_EVENTS = 15;
	private static final int AROUND_SECONDS = 5;
	private static final int LOGGED_PACKETS = 40;
	private static final int SUMMARY_LENGTH = 160;
	private static final int TOP_TYPES = 25;
	private static final int SECOND_TYPES = 3;
	private static final int SECONDS_PER_MINUTE = 60;
	private static final ZoneId ZONE = ZoneId.systemDefault();
	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZONE);
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZONE);
	private static final DateTimeFormatter PRECISE = DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZONE);
	private static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("HH:mm").withZone(ZONE);

	private final ModuleContext ctx;
	private final LagText lag;

	public PacketAgentReport(ModuleContext ctx) {
		this.ctx = ctx;
		this.lag = new LagText(ctx);
	}

	public String build(SavedLog log, LagEvent focus) {
		List<RateSecond> seconds = log.seconds();
		List<LagEvent> events = new ArrayList<>(log.lag());
		events.sort((a, b) -> Long.compare(b.start(), a.start()));
		StringBuilder out = new StringBuilder();
		out.append("# ").append(this.text("agent.title")).append("\n\n");
		out.append(this.text("agent.intro")).append("\n\n");
		if (focus != null) {
			out.append(this.text("agent.focus", this.resolve(this.lag.name(focus)), TIME.format(Instant.ofEpochMilli(focus.start())))).append("\n\n");
		}
		this.environment(out, log, seconds);
		this.glossary(out);
		this.summary(out, seconds, events);
		this.events(out, events, focus);
		this.details(out, log, seconds, events, focus);
		this.minutes(out, seconds, events);
		this.types(out, seconds);
		return out.toString();
	}

	private void environment(StringBuilder out, SavedLog log, List<RateSecond> seconds) {
		GameInfo game = this.ctx.platform().game();
		this.heading(out, "agent.environment");
		this.item(out, "agent.env.minecraft", game.versionName());
		this.item(out, "agent.env.loupe", game.modVersion());
		this.item(out, "agent.env.java", System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")");
		this.item(out, "agent.env.os", System.getProperty("os.name") + " " + System.getProperty("os.version") + " " + System.getProperty("os.arch"));
		this.item(out, "agent.env.cpu", String.valueOf(Runtime.getRuntime().availableProcessors()));
		this.item(out, "agent.env.heap", PacketRateUtil.megabytes(Runtime.getRuntime().maxMemory()));
		this.item(out, "agent.env.gc", String.join(", ", JvmUtil.collectors()));
		List<String> flags = JvmUtil.flags();
		if (!flags.isEmpty()) {
			this.item(out, "agent.env.flags", "`" + String.join(" ", flags) + "`");
		}
		this.item(out, "agent.env.server", log.server() == null ? this.text("agent.env.singleplayer") : log.server());
		if (seconds.isEmpty()) {
			this.item(out, "agent.env.recorded", this.text("agent.env.recorded.none"));
		} else {
			long from = seconds.get(0).start();
			long to = seconds.get(seconds.size() - 1).start() + 1000L;
			this.item(out, "agent.env.recorded", this.text("agent.env.recorded.value", DATE.format(Instant.ofEpochMilli(from)), TIME.format(Instant.ofEpochMilli(to)), PacketRateUtil.duration(to - from)));
		}
		out.append('\n');
	}

	private void glossary(StringBuilder out) {
		this.heading(out, "agent.glossary");
		for (int i = 1; i <= GLOSSARY_LINES; i++) {
			out.append("- ").append(this.text("agent.glossary." + i)).append('\n');
		}
		out.append('\n');
	}

	private void summary(StringBuilder out, List<RateSecond> seconds, List<LagEvent> events) {
		this.heading(out, "agent.summary");
		if (seconds.isEmpty()) {
			out.append(this.text("agent.summary.empty")).append("\n\n");
			return;
		}
		long incoming = 0;
		long outgoing = 0;
		RateSecond busiest = seconds.get(0);
		RateSecond slowest = null;
		double tpsSum = 0;
		int tpsCount = 0;
		for (RateSecond second : seconds) {
			incoming += second.incoming();
			outgoing += second.outgoing();
			if (second.total() > busiest.total()) {
				busiest = second;
			}
			if (second.tps() >= 0) {
				tpsSum += second.tps();
				tpsCount++;
				if (slowest == null || second.tps() < slowest.tps()) {
					slowest = second;
				}
			}
		}
		long span = this.span(seconds);
		this.item(out, "agent.summary.packets", this.text("agent.summary.packets.value", PacketRateUtil.count(incoming), PacketRateUtil.count(outgoing), PacketRateUtil.count(Math.round((incoming + outgoing) / (double) span))));
		this.item(out, "agent.summary.busiest", this.text("agent.summary.busiest.value", PacketRateUtil.count(busiest.total()), TIME.format(Instant.ofEpochMilli(busiest.start()))));
		if (slowest == null) {
			this.item(out, "agent.summary.tps", this.text("agent.summary.tps.none"));
		} else {
			this.item(out, "agent.summary.tps", this.text("agent.summary.tps.value", PacketRateUtil.tps((float) (tpsSum / tpsCount)), PacketRateUtil.tps(slowest.tps()), TIME.format(Instant.ofEpochMilli(slowest.start()))));
		}
		Map<LagKind, Integer> kinds = new EnumMap<>(LagKind.class);
		for (LagEvent event : events) {
			kinds.merge(event.kind(), 1, Integer::sum);
		}
		List<String> parts = new ArrayList<>();
		for (Map.Entry<LagKind, Integer> entry : kinds.entrySet()) {
			parts.add(this.resolve(this.ctx.tr("lag." + entry.getKey().key())) + " " + entry.getValue());
		}
		this.item(out, "agent.summary.lag", parts.isEmpty() ? this.text("agent.summary.lag.none") : String.join(", ", parts));
		out.append('\n');
	}

	private void events(StringBuilder out, List<LagEvent> events, LagEvent focus) {
		this.heading(out, "agent.events");
		if (events.isEmpty()) {
			out.append(this.text("agent.events.none")).append("\n\n");
			return;
		}
		this.header(out, "agent.column.started", "agent.column.kind", "agent.column.how_bad", "agent.column.gc", "agent.column.cause");
		for (LagEvent event : events) {
			String kind = this.resolve(this.lag.name(event)) + (this.same(event, focus) ? " " + this.text("agent.asked") : "");
			this.row(out, TIME.format(Instant.ofEpochMilli(event.start())), kind, PacketRateUtil.value(event), event.gc() > 0 ? PacketRateUtil.duration(event.gc()) : "-", this.resolve(this.lag.cause(event)));
		}
		out.append('\n');
	}

	private void details(StringBuilder out, SavedLog log, List<RateSecond> seconds, List<LagEvent> events, LagEvent focus) {
		List<LagEvent> detailed = new ArrayList<>();
		for (LagEvent event : events) {
			if (detailed.size() < DETAILED_EVENTS || this.same(event, focus)) {
				detailed.add(event);
			}
		}
		if (detailed.isEmpty()) {
			return;
		}
		this.heading(out, events.size() > detailed.size() ? "agent.details.some" : "agent.details", detailed.size(), events.size());
		Map<Long, RateSecond> bySecond = new HashMap<>();
		for (RateSecond second : seconds) {
			bySecond.put(second.second(), second);
		}
		for (LagEvent event : detailed) {
			this.detail(out, log, bySecond, event, this.same(event, focus));
		}
	}

	private void detail(StringBuilder out, SavedLog log, Map<Long, RateSecond> bySecond, LagEvent event, boolean asked) {
		out.append("### ").append(this.resolve(this.lag.name(event))).append(' ').append(this.text("agent.at", TIME.format(Instant.ofEpochMilli(event.start()))));
		if (asked) {
			out.append(' ').append(this.text("agent.asked"));
		}
		out.append("\n\n");
		this.item(out, "agent.event.what", this.resolve(this.lag.description(event)));
		this.item(out, "agent.event.when", this.text("agent.event.when.value", PRECISE.format(Instant.ofEpochMilli(event.start())), PRECISE.format(Instant.ofEpochMilli(event.end()))));
		this.item(out, "agent.event.cause", this.resolve(this.lag.cause(event)));
		this.item(out, "agent.event.meaning", this.resolve(this.lag.hint(event)));
		out.append('\n');

		out.append("#### ").append(this.text("agent.around")).append("\n\n");
		if (event.culprits().isEmpty()) {
			out.append(this.text("agent.around.none")).append("\n\n");
		} else {
			this.header(out, "agent.column.packet", "agent.column.in", "agent.column.out", "agent.column.usual", "agent.column.ratio");
			for (LagCulprit culprit : event.culprits()) {
				String ratio = PacketRateUtil.ratio(culprit);
				boolean unusual = PacketRateUtil.unusual(culprit);
				this.row(out, unusual ? "**" + culprit.name() + "**" : culprit.name(), String.valueOf(culprit.incoming()), String.valueOf(culprit.outgoing()), PacketRateUtil.usual(culprit), unusual && !ratio.isEmpty() ? "**" + ratio + "**" : ratio);
			}
			out.append('\n');
		}

		out.append("#### ").append(this.text("agent.seconds", AROUND_SECONDS)).append("\n\n");
		this.header(out, "agent.column.time", "agent.column.in", "agent.column.out", "agent.column.tps", "agent.column.top");
		long first = event.start() / 1000L - AROUND_SECONDS;
		long last = (event.end() - 1) / 1000L + AROUND_SECONDS;
		for (long second = first; second <= last; second++) {
			RateSecond rate = bySecond.get(second);
			String time = TIME.format(Instant.ofEpochSecond(second));
			if (event.overlaps(second * 1000L, second * 1000L + 1000L)) {
				time = "**" + time + "**";
			}
			if (rate == null) {
				this.row(out, time, "0", "0", "-", "");
			} else {
				this.row(out, time, String.valueOf(rate.incoming()), String.valueOf(rate.outgoing()), PacketRateUtil.tps(rate.tps()), this.topTypes(rate));
			}
		}
		out.append('\n');

		out.append("#### ").append(this.text("agent.logged")).append("\n\n");
		long from = event.start() - PacketRate.CONTEXT_MS;
		long to = event.end() + PacketRate.CONTEXT_MS;
		int shown = 0;
		int more = 0;
		for (PacketMessage message : log.messages()) {
			if (message.time() < from || message.time() > to) {
				continue;
			}
			if (shown >= LOGGED_PACKETS) {
				more++;
				continue;
			}
			String summary = PacketViewUtil.summary(message);
			if (summary.length() > SUMMARY_LENGTH) {
				summary = summary.substring(0, SUMMARY_LENGTH) + "...";
			}
			out.append("- `").append(PacketRateUtil.offset(message.time() - event.start())).append("` ").append(message.incoming() ? "IN " : "OUT ").append('`').append(message.name()).append('`');
			if (!summary.isBlank()) {
				out.append(' ').append(summary.replace('\n', ' '));
			}
			out.append('\n');
			shown++;
		}
		if (shown == 0) {
			out.append(this.text("agent.logged.none")).append('\n');
		} else if (more > 0) {
			out.append(this.text("agent.logged.more", more)).append('\n');
		}
		out.append('\n');
	}

	private void minutes(StringBuilder out, List<RateSecond> seconds, List<LagEvent> events) {
		if (seconds.isEmpty()) {
			return;
		}
		this.heading(out, "agent.minutes");
		Map<Long, List<RateSecond>> byMinute = new TreeMap<>();
		for (RateSecond second : seconds) {
			byMinute.computeIfAbsent(second.second() / SECONDS_PER_MINUTE, minute -> new ArrayList<>()).add(second);
		}
		this.header(out, "agent.column.minute", "agent.column.in", "agent.column.out", "agent.column.busiest", "agent.column.lowest_tps", "agent.column.lag");
		for (Map.Entry<Long, List<RateSecond>> entry : byMinute.entrySet()) {
			int incoming = 0;
			int outgoing = 0;
			int busiest = 0;
			float lowest = -1;
			for (RateSecond second : entry.getValue()) {
				incoming += second.incoming();
				outgoing += second.outgoing();
				busiest = Math.max(busiest, second.total());
				if (second.tps() >= 0 && (lowest < 0 || second.tps() < lowest)) {
					lowest = second.tps();
				}
			}
			long start = entry.getKey() * SECONDS_PER_MINUTE * 1000L;
			int lagged = 0;
			for (LagEvent event : events) {
				if (event.start() >= start && event.start() < start + SECONDS_PER_MINUTE * 1000L) {
					lagged++;
				}
			}
			this.row(out, MINUTE.format(Instant.ofEpochMilli(start)), PacketRateUtil.count(incoming), PacketRateUtil.count(outgoing), PacketRateUtil.count(busiest), PacketRateUtil.tps(lowest), lagged == 0 ? "" : String.valueOf(lagged));
		}
		out.append('\n');
	}

	private void types(StringBuilder out, List<RateSecond> seconds) {
		if (seconds.isEmpty()) {
			return;
		}
		Map<String, PacketStats> totals = new LinkedHashMap<>();
		Map<String, Integer> peaks = new HashMap<>();
		for (RateSecond second : seconds) {
			for (Map.Entry<String, PacketStats> entry : second.types().entrySet()) {
				totals.merge(entry.getKey(), entry.getValue(), (current, added) -> new PacketStats(current.incoming() + added.incoming(), current.outgoing() + added.outgoing()));
				peaks.merge(entry.getKey(), entry.getValue().total(), Math::max);
			}
		}
		this.heading(out, "agent.types", TOP_TYPES);
		out.append(this.text("agent.types.note")).append("\n\n");
		this.header(out, "agent.column.packet", "agent.column.in", "agent.column.out", "agent.column.per_second", "agent.column.busiest");
		long span = this.span(seconds);
		for (Map.Entry<String, PacketStats> entry : PacketRateUtil.top(totals, TOP_TYPES)) {
			PacketStats stats = entry.getValue();
			this.row(out, entry.getKey(), PacketRateUtil.count(stats.incoming()), PacketRateUtil.count(stats.outgoing()), String.format(Locale.ROOT, "%.1f", stats.total() / (double) span), String.valueOf(peaks.get(entry.getKey())));
		}
		out.append('\n');
	}

	private String topTypes(RateSecond second) {
		List<String> parts = new ArrayList<>();
		for (Map.Entry<String, PacketStats> entry : PacketRateUtil.top(second.types(), SECOND_TYPES)) {
			parts.add(entry.getKey() + " " + entry.getValue().total());
		}
		return String.join(", ", parts);
	}

	private long span(List<RateSecond> seconds) {
		return Math.max(1L, seconds.get(seconds.size() - 1).second() - seconds.get(0).second() + 1);
	}

	private boolean same(LagEvent event, LagEvent focus) {
		return focus != null && event.kind() == focus.kind() && event.start() == focus.start();
	}

	private void heading(StringBuilder out, String key, Object... args) {
		out.append("## ").append(this.text(key, args)).append("\n\n");
	}

	private void header(StringBuilder out, String... keys) {
		StringBuilder rule = new StringBuilder("|");
		out.append('|');
		for (String key : keys) {
			out.append(' ').append(this.text(key)).append(" |");
			rule.append(" --- |");
		}
		out.append('\n').append(rule).append('\n');
	}

	private void row(StringBuilder out, String... cells) {
		out.append('|');
		for (String cell : cells) {
			out.append(' ').append(PacketRateUtil.cell(cell)).append(" |");
		}
		out.append('\n');
	}

	private void item(StringBuilder out, String key, String value) {
		out.append("- ").append(this.text(key)).append(": ").append(value).append('\n');
	}

	private String text(String key, Object... args) {
		return this.resolve(this.ctx.tr(key, args));
	}

	private String resolve(Text text) {
		return TextResolveUtil.resolve(text, this.host());
	}

	private UiHost host() {
		return this.ctx.client().screens().host();
	}
}
