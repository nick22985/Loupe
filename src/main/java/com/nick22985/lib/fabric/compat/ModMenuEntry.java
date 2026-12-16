package com.nick22985.lib.fabric.compat;

import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.client.FabricClientPlatform;
import com.nick22985.lib.fabric.ui.HostScreen;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.ui.settings.SettingsScreen;
import com.nick22985.lib.util.ReleaseUtil;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import java.util.Map;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class ModMenuEntry implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> {
			Kernel kernel = LibRuntime.INSTANCE.kernel();
			FabricClientPlatform platform = (FabricClientPlatform) kernel.platform().client();
			return new HostScreen(new SettingsScreen(kernel), parent, platform.host());
		};
	}

	@Override
	public Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
		return Map.of(ReleaseUtil.BUNDLE, this.getModConfigScreenFactory());
	}
}
