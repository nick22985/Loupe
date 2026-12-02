package com.nick22985.lib.gametest;

import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.platform.CameraView;
import com.nick22985.lib.render.WorldLayer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public class RenderGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		TestWorldLayer depth = new TestWorldLayer(true);
		TestWorldLayer xray = new TestWorldLayer(false);
		kernel.registries().get(WorldLayer.REGISTRY).register("editor", "gametest_depth", depth, 0);
		kernel.registries().get(WorldLayer.REGISTRY).register("editor", "gametest_xray", xray, 1);
		boolean[] hud = {true};
		kernel.hooks().on(CoreHooks.HUD_RENDER, event -> {
			if (hud[0]) {
				event.canvas().fill(2, 2, 120, 14, 0xA0000000);
				event.canvas().text("HUD hook " + event.canvas().width() + "x" + event.canvas().height(), 4, 4, 0xFFFFFF55, true);
			}
		});
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
			context.waitTicks(20);
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("fill -2 -60 5 2 -58 5 minecraft:stone");
			world.getServer().runCommand("tp @a 0 -60 0 0 10");
			context.waitTicks(60);
			CameraView camera = context.computeOnClient(client -> kernel.platform().client().world().camera());
			if (camera == null || Math.abs(camera.look().z() - 0.98) > 0.05) {
				throw new AssertionError("Camera view was " + camera);
			}
			context.takeScreenshot("render-layers");
			if (depth.builds() != 1 || xray.builds() != 1) {
				throw new AssertionError("Layers rebuilt without a revision change: " + depth.builds() + ", " + xray.builds());
			}
		} finally {
			depth.hide();
			xray.hide();
			hud[0] = false;
		}
	}
}
