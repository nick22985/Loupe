package com.nick22985.lib.gametest;

import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.compat.ModMenuEntry;
import com.nick22985.lib.fabric.ui.HostScreen;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.module.ModuleInfo;
import com.nick22985.lib.util.ReleaseUtil;
import com.terraformersmc.modmenu.ModMenu;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public class SmokeGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		if (kernel == null) {
			throw new AssertionError("Kernel didn't start");
		}
		for (ModuleInfo info : kernel.modules()) {
			System.out.println("[SmokeGameTest] module " + info.id() + " " + info.state() + (info.reason() == null ? "" : " " + info.reason()));
			if (!info.enabled() && info.module().enabledByDefault()) {
				throw new AssertionError("Module " + info.id() + " is " + info.state());
			}
		}
		context.setScreen(() -> new ModMenuEntry().getModConfigScreenFactory().create(null));
		context.waitTicks(5);
		//? if >=26.2 {
		boolean open = context.computeOnClient(client -> client.gui.screen() instanceof HostScreen);
		//?} else
		//boolean open = context.computeOnClient(client -> client.screen instanceof HostScreen);
		if (!open) {
			throw new AssertionError("Settings screen didn't open");
		}
		context.takeScreenshot("smoke-settings");
		context.setScreen(() -> null);
		context.setScreen(() -> ModMenu.getConfigScreen(ReleaseUtil.BUNDLE, null));
		context.waitTicks(5);
		//? if >=26.2 {
		boolean bundled = context.computeOnClient(client -> client.gui.screen() instanceof HostScreen);
		//?} else
		//boolean bundled = context.computeOnClient(client -> client.screen instanceof HostScreen);
		if (!bundled) {
			throw new AssertionError("ModMenu has no settings screen for the loupe jar");
		}
		context.setScreen(() -> null);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitTicks(20);
			context.takeScreenshot("smoke-world");
		}
	}
}
