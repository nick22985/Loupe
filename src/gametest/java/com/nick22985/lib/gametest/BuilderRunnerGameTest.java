package com.nick22985.lib.gametest;

import com.nick22985.lib.config.Setting;
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.ui.HostScreen;
import com.nick22985.lib.module.Kernel;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public class BuilderRunnerGameTest implements FabricClientGameTest {
	private static final String SCRIPT = String.join("\n",
		"# floor markers",
		"/setblock 0 -60 0 minecraft:gold_block",
		"",
		"/setblock 1 -60 0 minecraft:gold_block",
		"setblock 2 -60 0 minecraft:gold_block",
		"  /setblock 3 -60 0 minecraft:gold_block",
		"/setblock 4 -60 0 minecraft:gold_block",
		"/time set 1000");

	@Override
	@SuppressWarnings("unchecked")
	public void runTest(ClientGameTestContext context) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		Setting<String> selected = (Setting<String>) kernel.config().section("builder-runner").setting("selected");
		Setting<Integer> delay = (Setting<Integer>) kernel.config().section("builder-runner").setting("delay");
		String oldSelected = selected.get();
		Path scripts = kernel.platform().game().gameDir().resolve("builder").resolve("scripts");
		this.write(scripts, "Markers", SCRIPT);
		this.write(scripts, "Spawn flags", "/rg flag __global__ tnt deny\n/rg flag __global__ creeper-explosion deny");
		int oldDelay = delay.get();
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
			context.waitTicks(20);
			world.getServer().runCommand("tp @a 2 -59 -4 0 30");
			context.runOnClient(client -> {
				selected.set("Markers");
				delay.set(10);
			});
			context.runOnClient(client -> kernel.platform().client().commands().send("runner"));
			context.waitTicks(10);
			String shown = context.computeOnClient(client -> this.screen(client) instanceof HostScreen host ? host.ui().getClass().getSimpleName() : null);
			if (!"RunnerScreen".equals(shown)) {
				throw new AssertionError("/runner opened " + shown);
			}
			context.takeScreenshot("runner-ready");
			context.runOnClient(client -> kernel.platform().client().commands().execute("runner run Markers"));
			context.waitTicks(25);
			context.takeScreenshot("runner-running");
			context.waitTicks(60);
			context.takeScreenshot("runner-done");
			for (int x = 0; x <= 4; x++) {
				if (!this.gold(world, x)) {
					throw new AssertionError("The runner didn't place the block at x=" + x);
				}
			}

			world.getServer().runCommand("fill 0 -60 0 4 -60 0 minecraft:air");
			context.runOnClient(client -> delay.set(40));
			context.runOnClient(client -> kernel.platform().client().commands().execute("runner run Markers"));
			context.waitTicks(10);
			context.runOnClient(client -> kernel.platform().client().commands().execute("runner stop"));
			context.waitTicks(60);
			if (!this.gold(world, 0) || this.gold(world, 1)) {
				throw new AssertionError("/runner stop didn't stop after the first command");
			}

			context.setScreen(() -> null);
			context.waitTicks(5);
			context.runOnClient(client -> kernel.platform().client().commands().send("tools runner"));
			context.waitTicks(10);
			shown = context.computeOnClient(client -> this.screen(client) instanceof HostScreen host ? host.ui().getClass().getSimpleName() : null);
			if (!"RunnerScreen".equals(shown)) {
				throw new AssertionError("/tools runner opened " + shown);
			}
			context.getInput().resizeWindow(1920, 1080);
			context.waitTicks(10);
			context.takeScreenshot("runner-wide");
			context.getInput().resizeWindow(854, 480);
		} finally {
			context.runOnClient(client -> {
				selected.set(oldSelected);
				delay.set(oldDelay);
			});
		}
	}

	private void write(Path dir, String name, String script) {
		try {
			Files.createDirectories(dir);
			Files.writeString(dir.resolve(name + ".txt"), script, StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private boolean gold(TestSingleplayerContext world, int x) {
		return world.getServer().computeOnServer(server -> server.overworld().getBlockState(new BlockPos(x, -60, 0)).is(Blocks.GOLD_BLOCK));
	}

	private Object screen(Minecraft client) {
		//? if >=26.2 {
		return client.gui.screen();
		//?} else
		//return client.screen;
	}
}
