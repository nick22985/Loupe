package com.nick22985.packettools.packets.util;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.platform.PacketBundle;
import com.nick22985.lib.platform.PacketField;
import com.nick22985.lib.platform.PacketMessage;
import com.nick22985.lib.util.JsonUtil;
import com.nick22985.lib.util.PacketFieldUtil;
import com.nick22985.packettools.packets.PacketStats;
import com.nick22985.packettools.packets.SavedLog;
import com.nick22985.packettools.packets.rate.LagCulprit;
import com.nick22985.packettools.packets.rate.LagEvent;
import com.nick22985.packettools.packets.rate.LagKind;
import com.nick22985.packettools.packets.rate.RateSecond;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PacketLogFileUtil {
	public static final String FORMAT = "loupe-packets";
	public static final int VERSION = 1;
	private static final String INDENT = "    ";
	private static final int TOP_TYPES = 5;
	private static final DateTimeFormatter NAME_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss").withZone(ZoneId.systemDefault());
	private static final DateTimeFormatter LINE_TIME = DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneId.systemDefault());
	private static final DateTimeFormatter FULL_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

	private PacketLogFileUtil() {
	}

	public static String write(SavedLog log) {
		Map<String, Object> header = new LinkedHashMap<>();
		header.put("format", FORMAT);
		header.put("version", VERSION);
		header.put("saved", log.saved());
		if (log.server() != null) {
			header.put("server", log.server());
		}
		Map<String, Object> stats = new LinkedHashMap<>();
		for (Map.Entry<String, PacketStats> entry : log.stats().entrySet()) {
			stats.put(entry.getKey(), List.of(entry.getValue().incoming(), entry.getValue().outgoing()));
		}
		header.put("stats", stats);
		if (!log.seconds().isEmpty()) {
			List<Object> seconds = new ArrayList<>();
			for (RateSecond second : log.seconds()) {
				List<Object> types = new ArrayList<>();
				for (Map.Entry<String, PacketStats> entry : PacketRateUtil.top(second.types(), TOP_TYPES)) {
					types.add(List.of(entry.getKey(), entry.getValue().incoming(), entry.getValue().outgoing()));
				}
				seconds.add(List.of(second.second(), second.incoming(), second.outgoing(), (double) second.tps(), types));
			}
			header.put("seconds", seconds);
		}
		if (!log.lag().isEmpty()) {
			List<Object> lag = new ArrayList<>();
			for (LagEvent event : log.lag()) {
				lag.add(PacketLogFileUtil.lag(event));
			}
			header.put("lag", lag);
		}
		String head = JsonUtil.write(header);
		StringBuilder out = new StringBuilder(head.substring(0, head.length() - 1));
		out.append(",\"packets\":[");
		for (int i = 0; i < log.messages().size(); i++) {
			out.append(i == 0 ? "\n" : ",\n").append(JsonUtil.write(PacketLogFileUtil.message(log.messages().get(i))));
		}
		out.append("\n]}\n");
		return out.toString();
	}

	private static Map<String, Object> message(PacketMessage message) {
		Map<String, Object> out = new LinkedHashMap<>();
		out.put("time", message.time());
		out.put("dir", message.incoming() ? "in" : "out");
		out.put("name", message.name());
		if (message.bundle() != null) {
			out.put("bundle", List.of(message.bundle().id(), message.bundle().index(), message.bundle().size()));
		}
		out.put("fields", PacketLogFileUtil.fields(message.fields() == null ? List.of() : message.fields()));
		return out;
	}

	private static List<Object> fields(List<PacketField> fields) {
		List<Object> out = new ArrayList<>();
		for (PacketField field : fields) {
			Map<String, Object> node = new LinkedHashMap<>();
			node.put("name", field.name());
			node.put("value", field.value());
			if (field.node()) {
				node.put("children", PacketLogFileUtil.fields(field.children()));
			}
			out.add(node);
		}
		return out;
	}

	private static Map<String, Object> lag(LagEvent event) {
		Map<String, Object> out = new LinkedHashMap<>();
		out.put("kind", event.kind().key());
		out.put("start", event.start());
		out.put("end", event.end());
		out.put("value", event.value());
		out.put("gc", event.gc());
		List<Object> culprits = new ArrayList<>();
		for (LagCulprit culprit : event.culprits()) {
			culprits.add(List.of(culprit.name(), culprit.incoming(), culprit.outgoing(), culprit.usual()));
		}
		out.put("culprits", culprits);
		return out;
	}

	public static SavedLog read(String json) throws JsonException {
		Object root = JsonUtil.parse(json.strip(), true);
		if (root instanceof List<?> list) {
			return new SavedLog(null, 0, PacketLogFileUtil.messages(list), PacketLogFileUtil.count(PacketLogFileUtil.messages(list)));
		}
		if (!(root instanceof Map<?, ?> map) || !(map.get("packets") instanceof List<?> packets)) {
			throw new JsonException("Not a packet log: expected an object with a \"packets\" list", 0);
		}
		List<PacketMessage> messages = PacketLogFileUtil.messages(packets);
		Map<String, PacketStats> stats = new LinkedHashMap<>();
		if (map.get("stats") instanceof Map<?, ?> counts) {
			for (Map.Entry<?, ?> entry : counts.entrySet()) {
				if (entry.getValue() instanceof List<?> pair && pair.size() == 2) {
					stats.put(String.valueOf(entry.getKey()), new PacketStats(PacketLogFileUtil.integer(pair.get(0)), PacketLogFileUtil.integer(pair.get(1))));
				}
			}
		}
		if (stats.isEmpty()) {
			stats = PacketLogFileUtil.count(messages);
		}
		Object server = map.get("server");
		return new SavedLog(server == null ? null : String.valueOf(server), PacketLogFileUtil.number(map.get("saved")), messages, stats, PacketLogFileUtil.seconds(map.get("seconds")), PacketLogFileUtil.lag(map.get("lag")));
	}

	private static List<RateSecond> seconds(Object value) {
		List<RateSecond> seconds = new ArrayList<>();
		if (!(value instanceof List<?> list)) {
			return seconds;
		}
		for (Object item : list) {
			if (!(item instanceof List<?> row) || row.size() < 4) {
				continue;
			}
			Map<String, PacketStats> types = new LinkedHashMap<>();
			if (row.size() > 4 && row.get(4) instanceof List<?> entries) {
				for (Object entry : entries) {
					if (entry instanceof List<?> type && type.size() == 3) {
						types.put(String.valueOf(type.get(0)), new PacketStats(PacketLogFileUtil.integer(type.get(1)), PacketLogFileUtil.integer(type.get(2))));
					}
				}
			}
			float tps = row.get(3) instanceof Number number ? number.floatValue() : -1;
			seconds.add(new RateSecond(PacketLogFileUtil.number(row.get(0)), PacketLogFileUtil.integer(row.get(1)), PacketLogFileUtil.integer(row.get(2)), tps, types));
		}
		seconds.sort(Comparator.comparingLong(RateSecond::second));
		return seconds;
	}

	private static List<LagEvent> lag(Object value) {
		List<LagEvent> events = new ArrayList<>();
		if (!(value instanceof List<?> list)) {
			return events;
		}
		for (Object item : list) {
			if (!(item instanceof Map<?, ?> map) || !(map.get("kind") instanceof String key) || LagKind.of(key) == null) {
				continue;
			}
			List<LagCulprit> culprits = new ArrayList<>();
			if (map.get("culprits") instanceof List<?> entries) {
				for (Object entry : entries) {
					if (entry instanceof List<?> culprit && culprit.size() == 4) {
						double usual = culprit.get(3) instanceof Number number ? number.doubleValue() : -1;
						culprits.add(new LagCulprit(String.valueOf(culprit.get(0)), PacketLogFileUtil.integer(culprit.get(1)), PacketLogFileUtil.integer(culprit.get(2)), usual));
					}
				}
			}
			events.add(new LagEvent(LagKind.of(key), PacketLogFileUtil.number(map.get("start")), PacketLogFileUtil.number(map.get("end")), PacketLogFileUtil.number(map.get("value")), PacketLogFileUtil.number(map.get("gc")), culprits, true));
		}
		return events;
	}

	private static List<PacketMessage> messages(List<?> packets) throws JsonException {
		List<PacketMessage> messages = new ArrayList<>();
		for (Object packet : packets) {
			if (!(packet instanceof Map<?, ?> map) || !(map.get("name") instanceof String name)) {
				throw new JsonException("Packet " + messages.size() + " has no name", 0);
			}
			PacketBundle bundle = null;
			if (map.get("bundle") instanceof List<?> parts && parts.size() == 3) {
				bundle = new PacketBundle(PacketLogFileUtil.integer(parts.get(0)), PacketLogFileUtil.integer(parts.get(1)), PacketLogFileUtil.integer(parts.get(2)));
			}
			List<PacketField> fields = map.get("fields") instanceof List<?> list ? PacketLogFileUtil.parseFields(list) : List.of();
			messages.add(new PacketMessage(PacketLogFileUtil.number(map.get("time")), !"out".equals(map.get("dir")), name, fields, bundle));
		}
		return messages;
	}

	private static List<PacketField> parseFields(List<?> list) {
		List<PacketField> fields = new ArrayList<>();
		for (Object item : list) {
			if (item instanceof Map<?, ?> map) {
				List<PacketField> children = map.get("children") instanceof List<?> nested ? PacketLogFileUtil.parseFields(nested) : List.of();
				fields.add(new PacketField(String.valueOf(map.get("name")), map.get("value") == null ? "" : String.valueOf(map.get("value")), children));
			}
		}
		return fields;
	}

	public static Map<String, PacketStats> count(List<PacketMessage> messages) {
		Map<String, PacketStats> stats = new LinkedHashMap<>();
		for (PacketMessage message : messages) {
			stats.merge(message.name(), PacketStats.EMPTY.with(message), (current, added) -> current.with(message));
		}
		return stats;
	}

	public static String text(SavedLog log) {
		StringBuilder out = new StringBuilder("Packet log");
		if (log.saved() > 0) {
			out.append(", saved ").append(FULL_TIME.format(Instant.ofEpochMilli(log.saved())));
		}
		if (log.server() != null) {
			out.append(", server ").append(log.server());
		}
		out.append(", ").append(log.messages().size()).append(" packets\n");
		if (!log.lag().isEmpty()) {
			out.append("\nLag events\n");
			for (LagEvent event : log.lag()) {
				out.append('\n').append(LINE_TIME.format(Instant.ofEpochMilli(event.start()))).append(' ').append(PacketRateUtil.display(event.kind())).append(": ").append(PacketRateUtil.describe(event));
				for (LagCulprit culprit : event.culprits()) {
					out.append('\n').append(INDENT).append(culprit.name()).append(" in ").append(culprit.incoming()).append(", out ").append(culprit.outgoing());
					if (culprit.known()) {
						out.append(", usually ").append(PacketRateUtil.usual(culprit));
					}
				}
			}
			out.append("\n\nPackets\n");
		}
		for (PacketMessage message : log.messages()) {
			out.append('\n').append(LINE_TIME.format(Instant.ofEpochMilli(message.time()))).append(' ').append(message.incoming() ? "IN " : "OUT").append(' ');
			if (message.bundled() && !message.bundleHeader()) {
				out.append("  ");
			}
			out.append(message.name());
			if (message.fields() != null && !message.fields().isEmpty()) {
				for (String line : PacketFieldUtil.text(message.fields()).split("\n")) {
					out.append('\n').append(INDENT).append(line);
				}
			}
		}
		return out.append('\n').toString();
	}

	public static String fileName(String server, long time) {
		String base = server == null || server.isBlank() ? "singleplayer" : server;
		String name = base.replace(':', '_').replaceAll("[^A-Za-z0-9_.-]", "_") + "_" + NAME_TIME.format(Instant.ofEpochMilli(time));
		return name.startsWith(".") ? "_" + name : name;
	}

	public static String clean(String name) {
		String cleaned = name.strip().replaceAll("[^A-Za-z0-9_.-]", "_");
		return cleaned.startsWith(".") ? "_" + cleaned : cleaned;
	}

	private static int integer(Object value) {
		return (int) PacketLogFileUtil.number(value);
	}

	private static long number(Object value) {
		return value instanceof Number number ? number.longValue() : 0L;
	}
}
