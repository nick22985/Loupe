package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.JsonFieldUtil;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record ServerProfile(String source, String timezone, String teleport, List<String> worlds, List<String> triggers) {
	public static final String AUTO = "auto";

	public static ServerProfile defaults() {
		return new ServerProfile(AUTO, AUTO, AUTO, List.of(), List.of());
	}

	public static ServerProfile fromJson(Map<String, Object> json) {
		return new ServerProfile(JsonFieldUtil.string(json, "source", AUTO), JsonFieldUtil.string(json, "timezone", AUTO), JsonFieldUtil.string(json, "teleport", AUTO),
			List.copyOf(JsonFieldUtil.strings(json, "worlds")), List.copyOf(JsonFieldUtil.strings(json, "triggers")));
	}

	public Map<String, Object> toJson() {
		Map<String, Object> out = new LinkedHashMap<>();
		out.put("source", this.source);
		out.put("timezone", this.timezone);
		out.put("teleport", this.teleport);
		out.put("worlds", this.worlds);
		out.put("triggers", this.triggers);
		return out;
	}

	public ServerProfile withSource(String source) {
		return new ServerProfile(source, this.timezone, this.teleport, this.worlds, this.triggers);
	}

	public ServerProfile withTimezone(String timezone) {
		return new ServerProfile(this.source, timezone, this.teleport, this.worlds, this.triggers);
	}

	public ServerProfile withTeleport(String teleport) {
		return new ServerProfile(this.source, this.timezone, teleport, this.worlds, this.triggers);
	}

	public ServerProfile withWorlds(List<String> worlds) {
		return new ServerProfile(this.source, this.timezone, this.teleport, List.copyOf(worlds), this.triggers);
	}

	public ServerProfile withTriggers(List<String> triggers) {
		return new ServerProfile(this.source, this.timezone, this.teleport, this.worlds, List.copyOf(triggers));
	}
}
