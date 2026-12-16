package com.nick22985.forensics.render;

import com.nick22985.lib.config.ConfigSection;
import com.nick22985.lib.config.Setting;
import com.nick22985.lib.util.ColorUtil;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class DisplaySettings {
	public static final String DISPLAY = "display";
	public static final List<String> STYLES = List.of(
		"#minecraft:diamond_ores colour=#FF00FFFF width=3",
		"minecraft:ancient_debris colour=#FFB0662F width=3",
		"#minecraft:emerald_ores colour=#FF20E060 width=2",
		"#minecraft:gold_ores colour=#FFFFD700 width=2",
		"#minecraft:redstone_ores colour=#FFFF3030 width=2",
		"#minecraft:lapis_ores colour=#FF3050FF width=2",
		"#minecraft:iron_ores colour=#FFD8AF93 width=1.5",
		"#minecraft:base_stone_overworld colour=#40808080 width=1 inset=0.25",
		"* colour=#FFFF00FF width=1");
	public static final int BACKGROUND = 0xA8000000;
	public static final int FOREGROUND = 0xFFFFFFFF;
	private final Setting<Boolean> enabled;
	private final Setting<Boolean> shown;
	private final Setting<Boolean> outlines;
	private final Setting<Boolean> vectors;
	private final Setting<Boolean> vectorCreations;
	private final Setting<Boolean> vectorDestructions;
	private final Setting<Double> vectorMinLength;
	private final Setting<Boolean> vectorsThroughWalls;
	private final Setting<Boolean> flows;
	private final Setting<Boolean> labels;
	private final Setting<Boolean> annotations;
	private final Setting<Boolean> selection;
	private final Setting<Boolean> hud;
	private final Setting<Boolean> onlyOres;
	private final Setting<Boolean> shadeCreated;
	private final Setting<Integer> maxDistance;
	private final Setting<Integer> maxEdits;
	private final Setting<List<String>> styles;
	private final Setting<String> background;
	private final Setting<String> foreground;
	private final Map<String, Setting<Boolean>> layers = new LinkedHashMap<>();
	private long revision;

	public DisplaySettings(ConfigSection config, Setting<Boolean> enabled) {
		this.enabled = enabled;
		this.shown = this.track(config.bool("shown", true));
		this.outlines = this.track(config.bool("outlines", true));
		this.vectors = this.track(config.bool("vectors", true));
		this.vectorCreations = this.track(config.bool("vector_creations", false));
		this.vectorDestructions = this.track(config.bool("vector_destructions", true));
		this.vectorMinLength = this.track(config.decimal("vector_min_length", 4.0, 0, 64));
		this.vectorsThroughWalls = this.track(config.bool("vectors_through_walls", false));
		this.flows = this.track(config.bool("flows", true));
		this.labels = this.track(config.bool("labels", true));
		this.annotations = this.track(config.bool("annotations", true));
		this.selection = this.track(config.bool("selection", true));
		this.hud = this.track(config.bool("hud", true));
		this.onlyOres = this.track(config.bool("only_ores", false));
		this.shadeCreated = this.track(config.bool("shade_created", true));
		this.maxDistance = this.track(config.integer("max_distance", 256, 16, 1024));
		this.maxEdits = this.track(config.integer("max_edits", 50000, 1000, 500000));
		this.styles = this.track(config.stringList("styles", STYLES));
		this.background = this.track(config.string("billboard_background", ColorUtil.toArgbHex(BACKGROUND)));
		this.foreground = this.track(config.string("billboard_foreground", ColorUtil.toArgbHex(FOREGROUND)));
		this.layers.put("outlines", this.outlines);
		this.layers.put("vectors", this.vectors);
		this.layers.put("flows", this.flows);
		this.layers.put("labels", this.labels);
		this.layers.put("annotations", this.annotations);
		this.layers.put("selection", this.selection);
		this.layers.put("hud", this.hud);
	}

	public long revision() {
		return this.revision;
	}

	public void touch() {
		this.revision++;
	}

	public Map<String, Setting<Boolean>> layers() {
		return this.layers;
	}

	public Setting<Boolean> shown() {
		return this.shown;
	}

	public boolean outlines() {
		return this.on() && this.outlines.get();
	}

	public boolean vectors() {
		return this.on() && this.vectors.get();
	}

	public boolean flows() {
		return this.on() && this.flows.get();
	}

	public Setting<Boolean> vectorCreations() {
		return this.vectorCreations;
	}

	public Setting<Boolean> vectorDestructions() {
		return this.vectorDestructions;
	}

	public Setting<Double> vectorMinLength() {
		return this.vectorMinLength;
	}

	public boolean vectorsThroughWalls() {
		return this.vectorsThroughWalls.get();
	}

	public boolean labels() {
		return this.on() && this.labels.get();
	}

	public boolean annotations() {
		return this.on() && this.annotations.get();
	}

	public boolean selection() {
		return this.on() && this.selection.get();
	}

	public boolean hud() {
		return this.on() && this.hud.get();
	}

	public boolean onlyOres() {
		return this.onlyOres.get();
	}

	public boolean shadeCreated() {
		return this.shadeCreated.get();
	}

	public int maxDistance() {
		return this.maxDistance.get();
	}

	public int maxEdits() {
		return this.maxEdits.get();
	}

	public List<String> styles() {
		return this.styles.get();
	}

	public int background() {
		return this.argb(this.background, BACKGROUND);
	}

	public int foreground() {
		return this.argb(this.foreground, FOREGROUND);
	}

	private boolean on() {
		return this.enabled.get() && this.shown.get();
	}

	private int argb(Setting<String> setting, int fallback) {
		Integer parsed = ColorUtil.parseArgb(setting.get());
		return parsed == null ? fallback : parsed;
	}

	private <T> Setting<T> track(Setting<T> setting) {
		return setting.category(DISPLAY).onChange(value -> this.revision++);
	}
}
