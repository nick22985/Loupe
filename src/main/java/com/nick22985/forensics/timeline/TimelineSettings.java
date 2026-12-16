package com.nick22985.forensics.timeline;

import com.nick22985.lib.config.ConfigSection;
import com.nick22985.lib.config.Setting;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TimelineSettings {
	public static final String CATEGORY = "timeline";
	private final Setting<Double> speed;
	private final Setting<Boolean> blocks;
	private final Setting<Boolean> items;
	private final Setting<Boolean> effects;
	private final Setting<Integer> trail;
	private final Setting<Boolean> hud;

	public TimelineSettings(ConfigSection config) {
		this.speed = config.decimal("speed", 5.0, 0.5, 200).category(CATEGORY);
		this.blocks = config.bool("blocks", true).category(CATEGORY);
		this.items = config.bool("items", true).category(CATEGORY);
		this.effects = config.bool("effects", true).category(CATEGORY);
		this.trail = config.integer("trail", 6, 0, 64).category(CATEGORY);
		this.hud = config.bool("hud", true).category(CATEGORY);
	}

	public Setting<Double> speed() {
		return this.speed;
	}

	public Setting<Boolean> blocks() {
		return this.blocks;
	}

	public Setting<Boolean> items() {
		return this.items;
	}

	public boolean effects() {
		return this.effects.get();
	}

	public int trail() {
		return this.trail.get();
	}

	public boolean hud() {
		return this.hud.get();
	}
}
