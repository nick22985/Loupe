package com.nick22985.builder.vision;

import com.nick22985.lib.config.ConfigSection;
import com.nick22985.lib.config.Setting;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class VisionSettings {
	private static final String REVEAL = "reveal";
	private static final String LIGHT = "light";
	private static final String ZOOM = "zoom";
	private final Setting<Boolean> reveal;
	private final Setting<Boolean> barriers;
	private final Setting<Boolean> lights;
	private final Setting<Boolean> voids;
	private final Setting<Boolean> invisible;
	private final Setting<Boolean> fullbright;
	private final Setting<Boolean> timeFixed;
	private final Setting<Integer> time;
	private final Setting<Integer> zoomFactor;
	private final Setting<Boolean> zoomSmooth;
	private Runnable listener = () -> {
	};

	public VisionSettings(ConfigSection config) {
		this.reveal = this.watch(config.bool("reveal", false), REVEAL);
		this.barriers = this.watch(config.bool("reveal_barriers", true), REVEAL);
		this.lights = this.watch(config.bool("reveal_lights", true), REVEAL);
		this.voids = this.watch(config.bool("reveal_voids", true), REVEAL);
		this.invisible = this.watch(config.bool("reveal_invisible", true), REVEAL);
		this.fullbright = this.watch(config.bool("fullbright", false), LIGHT);
		this.timeFixed = this.watch(config.bool("time_fixed", false), LIGHT);
		this.time = this.watch(config.integer("time", 6000, 0, 23999), LIGHT);
		this.zoomFactor = this.watch(config.integer("zoom_factor", 4, 2, 50), ZOOM);
		this.zoomSmooth = this.watch(config.bool("zoom_smooth", true), ZOOM);
	}

	public void onChange(Runnable listener) {
		this.listener = listener;
	}

	public Setting<Boolean> reveal() {
		return this.reveal;
	}

	public List<String> revealedBlocks() {
		List<String> ids = new ArrayList<>();
		if (!this.reveal.get()) {
			return ids;
		}
		if (this.barriers.get()) {
			ids.add("minecraft:barrier");
		}
		if (this.lights.get()) {
			ids.add("minecraft:light");
		}
		if (this.voids.get()) {
			ids.add("minecraft:structure_void");
		}
		return ids;
	}

	public boolean revealsEntities() {
		return this.reveal.get() && this.invisible.get();
	}

	public Setting<Boolean> fullbright() {
		return this.fullbright;
	}

	public Setting<Boolean> timeFixed() {
		return this.timeFixed;
	}

	public Setting<Integer> time() {
		return this.time;
	}

	public int zoomFactor() {
		return this.zoomFactor.get();
	}

	public boolean zoomSmooth() {
		return this.zoomSmooth.get();
	}

	private <T> Setting<T> watch(Setting<T> setting, String category) {
		return setting.category(category).onChange(value -> this.listener.run());
	}
}
