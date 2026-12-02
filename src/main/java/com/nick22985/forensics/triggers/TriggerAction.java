package com.nick22985.forensics.triggers;

import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record TriggerAction(TriggerActionKind kind, String argument) {
	public static final List<String> DISPLAY_STATES = List.of("on", "off", "toggle");

	public static TriggerAction parse(String text) throws TriggerException {
		String trimmed = text.strip();
		int space = trimmed.indexOf(' ');
		String verb = (space < 0 ? trimmed : trimmed.substring(0, space)).toLowerCase(Locale.ROOT);
		String argument = space < 0 ? "" : trimmed.substring(space + 1).strip();
		switch (verb) {
			case "command" -> {
				if (argument.isEmpty()) {
					throw new TriggerException("command needs a command to run, like: command /region info {1}");
				}
				return new TriggerAction(TriggerActionKind.COMMAND, argument);
			}
			case "display" -> {
				String state = argument.toLowerCase(Locale.ROOT);
				if (!DISPLAY_STATES.contains(state)) {
					throw new TriggerException("display needs on, off or toggle");
				}
				return new TriggerAction(TriggerActionKind.DISPLAY, state);
			}
			case "notify" -> {
				return new TriggerAction(TriggerActionKind.NOTIFY, argument);
			}
			default -> throw new TriggerException("Unknown action: " + verb + ". Use command, display or notify");
		}
	}

	public String format() {
		String verb = this.kind.name().toLowerCase(Locale.ROOT);
		return this.argument.isEmpty() ? verb : verb + " " + this.argument;
	}
}
