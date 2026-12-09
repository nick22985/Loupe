package com.nick22985.builder.runner;

import com.nick22985.lib.config.ConfigSection;
import com.nick22985.lib.config.Setting;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class RunnerSettings {
	private final Setting<Integer> delay;
	private final Setting<Boolean> progress;
	private final Setting<String> selected;

	public RunnerSettings(ConfigSection config) {
		this.delay = config.integer("delay", 20, 1, 1200);
		this.progress = config.bool("progress", true);
		this.selected = config.string("selected", "").hidden();
	}

	public Setting<Integer> delay() {
		return this.delay;
	}

	public boolean progress() {
		return this.progress.get();
	}

	public Setting<String> selected() {
		return this.selected;
	}
}
