package com.nick22985.packettools.packets;

import java.util.Set;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public enum PacketKind {
	MOVEMENT("movement", "move_player_pos", "move_player_pos_rot", "move_player_rot", "move_player_status_only", "move_entity_pos", "move_entity_pos_rot", "move_entity_rot", "move_vehicle", "move_minecart_along_track", "rotate_head", "set_entity_motion", "teleport_entity", "entity_position_sync", "player_position", "accept_teleportation", "player_rotation", "client_tick_end", "player_input", "player_command"),
	WORLD("world", "level_chunk_with_light", "forget_level_chunk", "light_update", "chunk_batch_start", "chunk_batch_finished", "chunk_batch_received", "set_chunk_cache_center", "set_chunk_cache_radius", "set_simulation_distance", "block_update", "section_blocks_update", "block_changed_ack", "block_event", "block_destruction", "block_entity_data", "level_event", "set_time", "game_event", "initialize_border", "set_default_spawn_position", "explode"),
	ENTITIES("entities", "add_entity", "remove_entities", "set_entity_data", "set_entity_link", "set_equipment", "set_passengers", "entity_event", "update_attributes", "update_mob_effect", "remove_mob_effect", "take_item_entity", "animate", "hurt_animation", "damage_event", "set_health", "set_experience", "player_abilities", "interact", "swing", "attack"),
	CONTAINERS("containers", "open_screen", "container_set_content", "container_set_slot", "container_set_data", "container_click", "container_close", "container_button_click", "set_carried_item", "set_creative_mode_slot", "set_cursor_item", "set_player_inventory", "pick_item_from_block", "pick_item_from_entity", "use_item", "use_item_on", "player_action", "merchant_offers", "place_recipe", "recipe_book_add", "bundle_item_selected"),
	CHAT("chat", "chat", "chat_command", "chat_command_signed", "chat_ack", "chat_session_update", "system_chat", "player_chat", "disguised_chat", "delete_chat", "commands", "command_suggestion", "command_suggestions", "set_title_text", "set_subtitle_text", "set_titles_animation", "set_action_bar_text", "clear_titles", "tab_list"),
	EFFECTS("effects", "sound", "sound_entity", "stop_sound", "level_particles", "boss_event"),
	CONNECTION("connection", "keep_alive", "ping_request", "pong_response", "ping", "pong", "custom_payload", "login", "respawn", "player_info_update", "player_info_remove", "client_information", "client_command", "disconnect", "start_configuration", "configuration_acknowledged", "player_loaded", "server_data", "update_tags", "update_recipes", "update_advancements", "cookie_request", "cookie_response", "resource_pack_push", "resource_pack_pop", "resource_pack", "ticking_state", "ticking_step", "bundle", "bundle_delimiter"),
	OTHER("other");

	private static final String VANILLA = "minecraft:";

	private final String key;
	private final Set<String> names;

	PacketKind(String key, String... names) {
		this.key = key;
		this.names = Set.of(names);
	}

	public String key() {
		return this.key;
	}

	public static PacketKind of(String name) {
		String path = name.startsWith(VANILLA) ? name.substring(VANILLA.length()) : name;
		for (PacketKind kind : PacketKind.values()) {
			if (kind.names.contains(path)) {
				return kind;
			}
		}
		return OTHER;
	}
}
