package com.nick22985.packettools.packets;

import com.nick22985.lib.config.ConfigSection;
import com.nick22985.lib.config.Setting;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class PacketSettings {
	private static final List<String> NOISY = List.of(
		"minecraft:keep_alive",
		"minecraft:ping_request",
		"minecraft:pong_response",
		"minecraft:client_tick_end",
		"minecraft:move_player_pos",
		"minecraft:move_player_pos_rot",
		"minecraft:move_player_rot",
		"minecraft:move_player_status_only",
		"minecraft:move_entity_pos",
		"minecraft:move_entity_pos_rot",
		"minecraft:move_entity_rot",
		"minecraft:move_minecart_along_track",
		"minecraft:rotate_head",
		"minecraft:set_entity_motion",
		"minecraft:teleport_entity",
		"minecraft:entity_position_sync",
		"minecraft:set_entity_data",
		"minecraft:update_attributes",
		"minecraft:level_chunk_with_light",
		"minecraft:forget_level_chunk",
		"minecraft:light_update",
		"minecraft:chunk_batch_start",
		"minecraft:chunk_batch_finished",
		"minecraft:chunk_batch_received",
		"minecraft:set_chunk_cache_center",
		"minecraft:set_time",
		"minecraft:sound",
		"minecraft:sound_entity",
		"minecraft:level_particles"
	);

	private final Setting<List<String>> hidden;
	private final Setting<Boolean> hud;

	public PacketSettings(ConfigSection config) {
		this.hidden = config.stringList("hidden", NOISY);
		this.hud = config.bool("hud", false);
	}

	public boolean hud() {
		return this.hud.get();
	}

	public void hud(boolean hud) {
		this.hud.set(hud);
	}

	public Set<String> hidden() {
		return new TreeSet<>(this.hidden.get());
	}

	public void onChange(Runnable listener) {
		this.hidden.onChange(value -> listener.run());
	}

	public void hideNoisy() {
		this.hidden.set(NOISY);
	}

	public void showAll() {
		this.hidden.set(List.of());
	}

	public void hidden(List<String> names, boolean hide) {
		Set<String> next = new TreeSet<>(this.hidden.get());
		if (hide) {
			next.addAll(names);
		} else {
			next.removeAll(names);
		}
		this.hidden.set(new ArrayList<>(next));
	}

	public void toggle(String name) {
		List<String> next = new ArrayList<>(this.hidden.get());
		if (!next.remove(name)) {
			next.add(name);
		}
		this.hidden.set(next);
	}
}
