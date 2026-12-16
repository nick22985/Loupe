package com.nick22985.forensics.api;

import com.nick22985.forensics.api.query.DriverConfig;
import com.nick22985.lib.config.ConfigSection;
import com.nick22985.lib.config.Setting;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ForensicsSettings {
	public static final String GENERAL = "general";
	public static final String WORLDS = "worlds";
	public static final String QUERY = "query";
	public static final String ORES = "ores";
	public static final String RATIO = "ratio";
	public static final String CHAT = "chat";
	public static final List<String> HOST_BLOCKS = List.of("minecraft:stone", "minecraft:deepslate", "minecraft:tuff", "minecraft:granite", "minecraft:diorite", "minecraft:andesite");
	public static final List<String> ORE_BLOCKS = List.of("minecraft:diamond_ore", "minecraft:deepslate_diamond_ore");
	public static final List<String> RECOLOURS = List.of("#FF5555", "#FFAA00", "#FFFF55", "#55FF55", "#55FFFF", "#5555FF", "#FF55FF");
	private final Setting<Boolean> enabled;
	private final Setting<List<String>> worldMap;
	private final Setting<Boolean> autoPage;
	private final Setting<Integer> maxPages;
	private final Setting<Integer> minInterval;
	private final Setting<Integer> timeout;
	private final Setting<Integer> prePostCount;
	private final Setting<Boolean> parsePlayerChat;
	private final Setting<OreOrder> oreOrder;
	private final Setting<Integer> gapMinutes;
	private final Setting<Integer> minDeposits;
	private final Setting<List<String>> hostBlocks;
	private final Setting<List<String>> oreBlocks;
	private final Setting<Boolean> reformat;
	private final Setting<Boolean> recolour;
	private final Setting<Integer> recolourDistance;
	private final Setting<List<String>> recolours;

	public ForensicsSettings(ConfigSection config) {
		this.enabled = config.bool("enabled", true).category(GENERAL);
		this.worldMap = config.stringList("world_map", WorldMap.DEFAULT_RULES).category(WORLDS);
		this.autoPage = config.bool("auto_page", true).category(QUERY);
		this.maxPages = config.integer("page_limit", 100, 1, 1000).category(QUERY);
		this.minInterval = config.integer("min_interval_ms", 1000, 0, 10000).category(QUERY);
		this.timeout = config.integer("timeout_seconds", 5, 1, 120).category(QUERY);
		this.prePostCount = config.integer("pre_post_count", 45, 1, 1000).category(QUERY);
		this.parsePlayerChat = config.bool("parse_player_chat", false).category(QUERY);
		this.oreOrder = config.enumeration("order", OreOrder.IMPORTANCE).category(ORES);
		this.gapMinutes = config.integer("gap_minutes", 7, 1, 120).category(RATIO);
		this.minDeposits = config.integer("min_deposits", 3, 1, 20).category(RATIO);
		this.hostBlocks = config.stringList("host_blocks", HOST_BLOCKS).category(RATIO);
		this.oreBlocks = config.stringList("ore_blocks", ORE_BLOCKS).category(RATIO);
		this.reformat = config.bool("reformat", true).category(CHAT);
		this.recolour = config.bool("recolour", true).category(CHAT);
		this.recolourDistance = config.integer("recolour_distance", 4, 1, 32).category(CHAT);
		this.recolours = config.stringList("recolour_colours", RECOLOURS).category(CHAT);
	}

	public Setting<Boolean> enabled() {
		return this.enabled;
	}

	public boolean on() {
		return this.enabled.get();
	}

	public Setting<List<String>> worldMapSetting() {
		return this.worldMap;
	}

	public WorldMap worldMap() {
		return WorldMap.parse(this.worldMap.get());
	}

	public DriverConfig driver() {
		return new DriverConfig(this.autoPage.get(), this.maxPages.get(), this.minInterval.get(), this.timeout.get() * 1000L, 1000);
	}

	public Setting<Boolean> autoPage() {
		return this.autoPage;
	}

	public int prePostCount() {
		return this.prePostCount.get();
	}

	public boolean parsePlayerChat() {
		return this.parsePlayerChat.get();
	}

	public Setting<OreOrder> oreOrder() {
		return this.oreOrder;
	}

	public int gapMinutes() {
		return this.gapMinutes.get();
	}

	public int minDeposits() {
		return this.minDeposits.get();
	}

	public List<String> hostBlocks() {
		return this.hostBlocks.get();
	}

	public List<String> oreBlocks() {
		return this.oreBlocks.get();
	}

	public boolean reformat() {
		return this.reformat.get();
	}

	public boolean recolour() {
		return this.recolour.get();
	}

	public int recolourDistance() {
		return this.recolourDistance.get();
	}

	public List<String> recolours() {
		return this.recolours.get();
	}
}
