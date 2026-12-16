package com.nick22985.forensics.api.source;

import com.nick22985.forensics.api.util.SourceUtil;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class QueryTemplates {
	public static final String PAGE = "page";
	public static final String PRE = "pre";
	public static final String POST = "post";
	public static final String SUM = "sum";
	public static final String PROBE = "probe";
	public static final String AREA = "area";
	public static final String AREA_PLAYER = "area_player";
	public static final String AREA_BLOCKS = "area_blocks";
	public static final String PLAYER = "player";
	public static final String INSPECT = "inspect";
	public static final String TRACE = "trace";
	public static final String TRACE_DROPS = "trace_drops";
	public static final String DEFAULT_TIME_FORMAT = "dd.MM.yyyy HH:mm:ss";
	private final Map<String, String> templates;
	private final DateTimeFormatter timeFormat;
	private final String blockSeparator;
	private final List<LookupAction> actions;

	public QueryTemplates(Map<String, String> templates, String timeFormat, String blockSeparator) {
		this(templates, timeFormat, blockSeparator, List.of());
	}

	public QueryTemplates(Map<String, String> templates, String timeFormat, String blockSeparator, List<LookupAction> actions) {
		this.templates = Map.copyOf(templates);
		this.timeFormat = DateTimeFormatter.ofPattern(timeFormat, Locale.ROOT);
		this.blockSeparator = blockSeparator;
		this.actions = List.copyOf(actions);
	}

	public List<LookupAction> actions() {
		return this.actions;
	}

	public LookupAction action(String id) {
		for (LookupAction action : this.actions) {
			if (action.id().equals(id)) {
				return action;
			}
		}
		return this.fallback();
	}

	public LookupAction fallback() {
		for (LookupAction action : this.actions) {
			if (action.argument().isBlank()) {
				return action;
			}
		}
		return this.actions.isEmpty() ? null : this.actions.get(0);
	}

	public boolean supports(String name) {
		return this.templates.containsKey(name);
	}

	public String template(String name) {
		return this.templates.get(name);
	}

	public Map<String, String> templates() {
		return this.templates;
	}

	public String page(int page) {
		return this.fill(PAGE, Map.of("page", Integer.toString(page)));
	}

	public String pre(String player, Instant time, int count, ZoneId zone, Instant now) {
		return this.around(PRE, player, time, count, zone, now);
	}

	public String post(String player, Instant time, int count, ZoneId zone, Instant now) {
		return this.around(POST, player, time, count, zone, now);
	}

	public String sum(String player, Instant from, Instant to, List<String> blocks, ZoneId zone, Instant now) {
		Map<String, String> values = new HashMap<>();
		values.put("player", player);
		values.put("from", this.timeFormat.format(from.atZone(zone)));
		values.put("to", this.timeFormat.format(to.atZone(zone)));
		values.put("from_ago", this.ago(from, now));
		values.put("to_ago", this.ago(to, now));
		values.put("blocks", this.names(blocks));
		return this.fill(SUM, values);
	}

	public String area(int radius, Duration since, String player, List<String> blocks) {
		return this.area(radius, since, player, blocks, null);
	}

	public String area(int radius, Duration since, String player, List<String> blocks, String action) {
		Map<String, String> values = new HashMap<>();
		values.put("action", this.argument(action));
		values.put("radius", Integer.toString(radius));
		values.put("since", this.since(since));
		String playerPart = player == null || player.isBlank() ? null : this.fill(AREA_PLAYER, Map.of("player", player.trim()));
		String blockPart = blocks == null || blocks.isEmpty() ? null : this.fill(AREA_BLOCKS, Map.of("blocks", this.names(blocks)));
		values.put("player", playerPart == null ? "" : playerPart);
		values.put("blocks", blockPart == null ? "" : blockPart);
		return this.fill(AREA, values);
	}

	public String player(String player, Duration since) {
		return this.player(player, since, null);
	}

	public String player(String player, Duration since, String action) {
		Map<String, String> values = new HashMap<>();
		values.put("action", this.argument(action));
		values.put("player", player.trim());
		values.put("since", this.since(since));
		return this.fill(PLAYER, values);
	}

	public String inspect() {
		return this.fill(INSPECT, Map.of());
	}

	public List<String> trace(List<String> items, Duration since) {
		Map<String, String> values = Map.of("item", this.names(items), "since", this.since(since));
		List<String> commands = new ArrayList<>();
		for (String name : List.of(TRACE, TRACE_DROPS)) {
			String command = this.fill(name, values);
			if (command != null) {
				commands.add(command);
			}
		}
		return commands;
	}

	public String probe() {
		return this.fill(PROBE, Map.of());
	}

	private String around(String name, String player, Instant time, int count, ZoneId zone, Instant now) {
		Map<String, String> values = new HashMap<>();
		values.put("player", player);
		values.put("time", this.timeFormat.format(time.atZone(zone)));
		values.put("count", Integer.toString(count));
		values.put("ago", this.ago(time, now));
		values.put("window", this.ago(time.minus(Duration.ofHours(1)), now));
		return this.fill(name, values);
	}

	private String names(List<String> blocks) {
		List<String> names = new ArrayList<>();
		for (String block : blocks) {
			int colon = block.indexOf(':');
			names.add(colon < 0 ? block : block.substring(colon + 1));
		}
		return String.join(this.blockSeparator, names);
	}

	private String argument(String id) {
		LookupAction action = this.action(id);
		return action == null || action.argument().isBlank() ? "" : " " + action.argument().trim();
	}

	private String since(Duration since) {
		return Math.max(1, since.toMinutes()) + "m";
	}

	private String ago(Instant time, Instant now) {
		return Math.max(1, Duration.between(time, now).getSeconds()) + "s";
	}

	private String fill(String name, Map<String, String> values) {
		String template = this.templates.get(name);
		return template == null ? null : SourceUtil.fill(template, values);
	}
}
