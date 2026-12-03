package com.nick22985.forensics.api.source;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.util.JsonFieldUtil;
import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.util.JsonUtil;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.PatternSyntaxException;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record PatternPack(String id, String name, List<String> commands, List<DateFormat> dateFormats, Map<String, Action> verbs, List<PatternRule> rules, QueryTemplates queries) {
	public static final String FOLDER = "forensics/sources/";
	private static final String TIME_FORMAT = "timeFormat";
	private static final String BLOCK_SEPARATOR = "blockSeparator";

	public PatternPack withQueries(QueryTemplates queries) {
		return new PatternPack(this.id, this.name, this.commands, this.dateFormats, this.verbs, this.rules, queries);
	}

	public static PatternPack fromResource(String path) throws IOException, PackException {
		return fromJson(resourceJson(path));
	}

	public static String resourceJson(String path) throws IOException {
		try (InputStream in = PatternPack.class.getClassLoader().getResourceAsStream(path)) {
			if (in == null) {
				throw new IOException("Missing " + path);
			}
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	public static PatternPack fromJson(String json) throws PackException {
		Map<String, Object> root;
		try {
			root = JsonUtil.parseObject(json);
		} catch (JsonException e) {
			throw new PackException("invalid JSON: " + e.getMessage());
		}
		String id = JsonFieldUtil.string(root, "id", null);
		if (id == null || id.isBlank()) {
			throw new PackException("missing id");
		}
		List<DateFormat> formats = new ArrayList<>();
		for (String format : JsonFieldUtil.strings(root, "dateFormats")) {
			try {
				formats.add(DateFormat.of(format));
			} catch (IllegalArgumentException e) {
				throw new PackException("bad date format " + format + ": " + e.getMessage());
			}
		}
		Map<String, Action> verbs = new HashMap<>();
		for (Map.Entry<String, String> entry : JsonFieldUtil.stringMap(root, "verbs").entrySet()) {
			verbs.put(entry.getKey().toLowerCase(Locale.ROOT), action(entry.getValue(), "verb " + entry.getKey()));
		}
		List<PatternRule> rules = new ArrayList<>();
		for (Map<String, Object> rule : JsonFieldUtil.objects(root, "rules")) {
			rules.add(rule(rule));
		}
		Map<String, String> templates = new LinkedHashMap<>(JsonFieldUtil.stringMap(root, "queries"));
		String timeFormat = templates.remove(TIME_FORMAT);
		String separator = templates.remove(BLOCK_SEPARATOR);
		QueryTemplates queries;
		try {
			queries = new QueryTemplates(templates, timeFormat == null ? QueryTemplates.DEFAULT_TIME_FORMAT : timeFormat, separator == null ? " " : separator, actions(root));
		} catch (IllegalArgumentException e) {
			throw new PackException("bad query time format: " + e.getMessage());
		}
		return new PatternPack(id, JsonFieldUtil.string(root, "name", id), List.copyOf(JsonFieldUtil.strings(root, "commands")), List.copyOf(formats), Map.copyOf(verbs), List.copyOf(rules), queries);
	}

	private static List<LookupAction> actions(Map<String, Object> root) throws PackException {
		List<LookupAction> actions = new ArrayList<>();
		for (Map<String, Object> action : JsonFieldUtil.objects(root, "actions")) {
			String id = JsonFieldUtil.string(action, "id", null);
			if (id == null || id.isBlank()) {
				throw new PackException("action without an id");
			}
			actions.add(new LookupAction(id, JsonFieldUtil.string(action, "label", id), JsonFieldUtil.string(action, "argument", "")));
		}
		return actions;
	}

	public PatternRule rule(String id) {
		for (PatternRule rule : this.rules) {
			if (rule.id().equals(id)) {
				return rule;
			}
		}
		return null;
	}

	public List<PackExample> examples() {
		List<PackExample> out = new ArrayList<>();
		for (PatternRule rule : this.rules) {
			for (String line : rule.examples()) {
				out.add(new PackExample(line, rule.id()));
			}
		}
		return out;
	}

	public List<String> check(List<PackExample> examples) {
		List<String> failures = new ArrayList<>();
		for (PackExample example : examples) {
			PatternRule rule = this.rule(example.rule());
			if (rule == null) {
				failures.add("rule " + example.rule() + " is missing");
			} else if (rule.match(example.line()) == null) {
				failures.add("rule " + example.rule() + " no longer matches \"" + example.line() + "\"");
			}
		}
		return failures;
	}

	private static PatternRule rule(Map<String, Object> json) throws PackException {
		String id = JsonFieldUtil.string(json, "id", null);
		if (id == null || id.isBlank()) {
			throw new PackException("rule without an id");
		}
		RuleKind kind = RuleKind.byName(JsonFieldUtil.string(json, "kind", ""));
		if (kind == null) {
			throw new PackException("rule " + id + " has no valid kind");
		}
		String pattern = JsonFieldUtil.string(json, "pattern", null);
		if (pattern == null) {
			throw new PackException("rule " + id + " has no pattern");
		}
		String actionName = JsonFieldUtil.string(json, "action", null);
		Action action = actionName == null ? null : action(actionName, "rule " + id);
		PatternRule rule;
		try {
			rule = PatternRule.of(id, kind, pattern, action, JsonFieldUtil.strings(json, "examples"));
		} catch (PatternSyntaxException e) {
			throw new PackException("rule " + id + " has a bad pattern: " + e.getDescription());
		}
		String missing = switch (kind) {
			case EDIT -> !rule.has("player", "block") ? "player and block" : !rule.has("verb") && action == null ? "verb or an action" : null;
			case COORDS, TELEPORT -> rule.has("x", "y", "z") ? null : "x, y and z";
			case PAGE -> rule.has("page", "pages") ? null : "page and pages";
			case SUM -> rule.has("created", "destroyed", "block") ? null : "created, destroyed and block";
			default -> null;
		};
		if (missing != null) {
			throw new PackException("rule " + id + " needs " + missing);
		}
		return rule;
	}

	private static Action action(String name, String where) throws PackException {
		try {
			return Action.valueOf(name.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			throw new PackException(where + " has an unknown action " + name);
		}
	}
}
