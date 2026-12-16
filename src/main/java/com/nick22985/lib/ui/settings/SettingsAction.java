package com.nick22985.lib.ui.settings;

import com.nick22985.lib.module.RegistryKey;
import com.nick22985.lib.text.Text;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public record SettingsAction(String section, Text label, Runnable run) {
	public static final RegistryKey<SettingsAction> REGISTRY = RegistryKey.of("settings_action", SettingsAction.class);
}
