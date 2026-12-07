package com.nick22985.builder.cui;

import com.nick22985.lib.config.ConfigSection;
import com.nick22985.lib.config.Setting;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class CuiSettings {
	private static final String DISPLAY = "display";
	private static final String SERVER = "server";
	private static final int SOLID = 0xCC000000;
	private static final int FAINT = 0x80000000;
	private final Setting<Boolean> shown;
	private final Setting<Boolean> grid;
	private final Setting<Boolean> throughWalls;
	private final Setting<Integer> edge;
	private final Setting<Integer> gridColour;
	private final Setting<Integer> first;
	private final Setting<Integer> second;
	private final Setting<Boolean> chatFallback;
	private final Setting<Boolean> autoSize;
	private long revision;

	public CuiSettings(ConfigSection config) {
		this.shown = this.display(config.bool("shown", true));
		this.grid = this.display(config.bool("grid", true));
		this.throughWalls = this.display(config.bool("through_walls", true));
		this.edge = this.display(config.color("edge_color", 0xCC3333));
		this.gridColour = this.display(config.color("grid_color", 0xCC4C4C));
		this.first = this.display(config.color("first_color", 0x33CC33));
		this.second = this.display(config.color("second_color", 0x3333CC));
		this.chatFallback = config.bool("chat_fallback", true).category(SERVER);
		this.autoSize = config.bool("auto_size", true).category(SERVER);
	}

	public Setting<Boolean> shown() {
		return this.shown;
	}

	public boolean grid() {
		return this.grid.get();
	}

	public boolean throughWalls() {
		return this.throughWalls.get();
	}

	public Palette palette() {
		return new Palette(SOLID | this.edge.get(), FAINT | this.gridColour.get(), SOLID | this.first.get(), SOLID | this.second.get());
	}

	public boolean chatFallback() {
		return this.chatFallback.get();
	}

	public boolean autoSize() {
		return this.autoSize.get();
	}

	public long revision() {
		return this.revision;
	}

	private <T> Setting<T> display(Setting<T> setting) {
		return setting.category(DISPLAY).onChange(value -> this.revision++);
	}
}
