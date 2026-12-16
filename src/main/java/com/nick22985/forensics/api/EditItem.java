package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.ItemUtil;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author nick22985 Created on 12/13/26 for NBT-Editor
 */
public record EditItem(String name, List<String> lines) {
	public static final String ID_PREFIX = "ID: #";
	public static final String UUID_PREFIX = "UUID: ";
	private static final Pattern ID = Pattern.compile("(?i)(?<![a-z])id\\s*:\\s*#(.+)");
	private static final Pattern UUID = Pattern.compile("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
	private static final Pattern LABELLED_UUID = Pattern.compile("(?i)uuid\\s*:\\s*#?\\s*(\\S+)");

	public EditItem {
		lines = List.copyOf(lines);
	}

	public String id() {
		for (String line : this.lines) {
			Matcher matcher = ID.matcher(line);
			if (matcher.find()) {
				String id = matcher.group(1).trim();
				if (!id.isEmpty()) {
					return id;
				}
			}
		}
		return null;
	}

	public String uuid() {
		for (String line : this.lines) {
			Matcher matcher = UUID.matcher(line);
			if (matcher.find()) {
				return matcher.group();
			}
		}
		for (String line : this.lines) {
			Matcher matcher = LABELLED_UUID.matcher(line);
			if (matcher.find()) {
				return matcher.group(1);
			}
		}
		return null;
	}

	public boolean identified() {
		return this.id() != null || this.uuid() != null;
	}

	public boolean matches(String wanted) {
		if (wanted.startsWith(ID_PREFIX) || wanted.startsWith(UUID_PREFIX)) {
			return ItemUtil.matches(ItemUtil.fromKey(wanted), this);
		}
		String needle = ItemUtil.normal(wanted);
		if (needle.isEmpty()) {
			return false;
		}
		if (this.name != null && ItemUtil.normal(this.name).contains(needle)) {
			return true;
		}
		for (String line : this.lines) {
			if (ItemUtil.normal(line).contains(needle)) {
				return true;
			}
		}
		return false;
	}
}
