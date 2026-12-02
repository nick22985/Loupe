package com.nick22985.forensics.screenshots;

import com.nick22985.lib.config.ConfigSection;
import com.nick22985.lib.config.Setting;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ScreenshotSettings {
	public static final String CATEGORY = "screenshots";
	private final Setting<Boolean> playerFolder;
	private final Setting<Boolean> playerSuffix;
	private final Setting<Boolean> dateFolder;

	public ScreenshotSettings(ConfigSection config) {
		this.playerFolder = config.bool("player_folder", true).category(CATEGORY);
		this.playerSuffix = config.bool("player_suffix", false).category(CATEGORY);
		this.dateFolder = config.bool("date_folder", false).category(CATEGORY);
	}

	public boolean playerFolder() {
		return this.playerFolder.get();
	}

	public boolean playerSuffix() {
		return this.playerSuffix.get();
	}

	public boolean dateFolder() {
		return this.dateFolder.get();
	}
}
