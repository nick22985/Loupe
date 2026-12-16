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
//? if >=1.20.4 {
import com.terraformersmc.modmenu.api.UpdateChecker;
import net.fabricmc.loader.api.FabricLoader;
//?}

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
	//? if >=1.20.4 {

	@Override
	public UpdateChecker getUpdateChecker() {
		return new ModMenuUpdateCheck(!FabricLoader.getInstance().isModLoaded(ReleaseUtil.BUNDLE));
	}

	@Override
	public Map<String, UpdateChecker> getProvidedUpdateCheckers() {
		return Map.of(ReleaseUtil.BUNDLE, new ModMenuUpdateCheck(true));
	}
	//?}
}
