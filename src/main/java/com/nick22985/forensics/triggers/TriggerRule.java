package com.nick22985.forensics.triggers;

import com.nick22985.forensics.triggers.util.TriggerUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record TriggerRule(boolean enabled, String name, TriggerScope scope, List<String> servers, int cooldown, TriggerAction action, Pattern pattern) {
	public static final String SEPARATOR = " | ";
	public static final int MAX_COOLDOWN = 86400;

	public static TriggerRule parse(String line) throws TriggerException {
		String[] parts = line.strip().split("\\s*\\|\\s*", 6);
		if (parts.length < 6) {
			throw new TriggerException("A trigger has six parts: on|off name | scope | servers | cooldown | action | regex");
		}
		String head = parts[0].strip();
		int space = head.indexOf(' ');
		String state = (space < 0 ? head : head.substring(0, space)).toLowerCase(Locale.ROOT);
		if (!state.equals("on") && !state.equals("off")) {
			throw new TriggerException("A trigger starts with on or off");
		}
		String name = space < 0 ? "" : head.substring(space + 1).strip();
		if (name.isEmpty()) {
			throw new TriggerException("A trigger needs a name after on or off");
		}
		TriggerScope scope;
		try {
			scope = TriggerScope.valueOf(parts[1].strip().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			throw new TriggerException("Unknown scope: " + parts[1] + ". Use all, player or system");
		}
		List<String> servers = new ArrayList<>();
		for (String server : parts[2].split(",")) {
			if (!server.isBlank()) {
				servers.add(server.strip().toLowerCase(Locale.ROOT));
			}
		}
		if (servers.isEmpty()) {
			servers.add("*");
		}
		int cooldown;
		try {
			cooldown = Integer.parseInt(parts[3].strip());
		} catch (NumberFormatException e) {
			throw new TriggerException("The cooldown must be a number of seconds: " + parts[3]);
		}
		if (cooldown < 0 || cooldown > MAX_COOLDOWN) {
			throw new TriggerException("The cooldown must be between 0 and " + MAX_COOLDOWN + " seconds");
		}
		TriggerAction action = TriggerAction.parse(parts[4]);
		Pattern pattern;
		try {
			pattern = Pattern.compile(parts[5]);
		} catch (PatternSyntaxException e) {
			throw new TriggerException("Bad pattern: " + e.getDescription());
		}
		String missing = TriggerUtil.missingGroup(action.argument(), pattern);
		if (missing != null) {
			throw new TriggerException("The pattern has no group called " + missing);
		}
		return new TriggerRule(state.equals("on"), name, scope, List.copyOf(servers), cooldown, action, pattern);
	}

	public String format() {
		return (this.enabled ? "on " : "off ") + this.name + SEPARATOR + this.scope.name().toLowerCase(Locale.ROOT) + SEPARATOR + String.join(",", this.servers)
			+ SEPARATOR + this.cooldown + SEPARATOR + this.action.format() + SEPARATOR + this.pattern.pattern();
	}

	public TriggerRule withEnabled(boolean enabled) {
		return new TriggerRule(enabled, this.name, this.scope, this.servers, this.cooldown, this.action, this.pattern);
	}

	public boolean appliesTo(String server) {
		for (String glob : this.servers) {
			if (TriggerUtil.glob(glob, server)) {
				return true;
			}
		}
		return false;
	}
}
