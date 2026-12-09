package com.nick22985.lib.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.config.ConfigSection;
import com.nick22985.lib.config.Setting;
import com.nick22985.lib.fabric.util.McCameraUtil;
import com.nick22985.lib.module.Kernel;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public class BuilderVisionGameTest implements FabricClientGameTest {
	private static final int REBUILD = 40;

	@Override
	public void runTest(ClientGameTestContext context) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
			context.waitTicks(20);
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("fill -8 -61 -2 12 -61 14 minecraft:stone");
			world.getServer().runCommand("fill 0 -60 6 6 -58 6 minecraft:barrier");
			world.getServer().runCommand("fill 0 -60 3 1 -59 3 minecraft:barrier");
			world.getServer().runCommand("setblock 3 -60 3 minecraft:light[level=0]");
			world.getServer().runCommand("setblock 4 -60 3 minecraft:light[level=7]");
			world.getServer().runCommand("setblock 5 -60 3 minecraft:light[level=15]");
			world.getServer().runCommand("fill 7 -60 3 8 -59 3 minecraft:structure_void");
			world.getServer().runCommand("summon armor_stand 0.5 -60 1.5 {Invisible:1b,NoGravity:1b}");
			world.getServer().runCommand("summon interaction 9.5 -60 4.5 {width:1f,height:1f}");
			world.getServer().runCommand("time set 18000");
			world.getServer().runCommand("tp @a 3.5 -59 -1.5 0 20");
			this.resetLeftovers(context, kernel);
			context.waitTicks(REBUILD);

			this.expectShape(context, RenderShape.INVISIBLE, "before reveal");
			context.takeScreenshot("builder-vision-hidden");
			context.getInput().pressKey(InputConstants.KEY_B);
			context.waitTicks(REBUILD);
			this.expectShape(context, RenderShape.MODEL, "after pressing B");
			boolean joined = context.computeOnClient(client -> {
				BlockState barrier = Blocks.BARRIER.defaultBlockState();
				return barrier.skipRendering(barrier, Direction.NORTH);
			});
			if (!joined) {
				throw new AssertionError("Faces between two revealed barriers are still drawn");
			}
			this.expectEntities(context, true);

			Path dark = context.takeScreenshot("builder-vision-reveal");
			this.run(context, kernel, "vision fullbright");
			context.waitTicks(10);
			Path bright = context.takeScreenshot("builder-vision-fullbright");
			if (this.brightness(bright) <= this.brightness(dark) + 10) {
				throw new AssertionError("Fullbright didn't light the world: " + this.brightness(dark) + " -> " + this.brightness(bright));
			}

			this.run(context, kernel, "vision time noon");
			context.waitTicks(5);
			long time = context.computeOnClient(this::dayTime);
			if (time % 24000 != 6000) {
				throw new AssertionError("/vision time noon showed time " + time);
			}
			this.run(context, kernel, "vision fullbright");
			context.waitTicks(10);
			context.takeScreenshot("builder-vision-noon");
			this.run(context, kernel, "vision time reset");
			context.waitTicks(5);
			time = context.computeOnClient(this::dayTime);
			if (time % 24000 < 18000 || time % 24000 > 18400) {
				throw new AssertionError("/vision time reset left time at " + time);
			}

			float fov = context.computeOnClient(this::fov);
			context.getInput().holdKey(InputConstants.KEY_Z);
			context.waitTicks(5);
			float zoomed = context.computeOnClient(this::fov);
			boolean smooth = context.computeOnClient(client -> client.options.smoothCamera);
			context.takeScreenshot("builder-vision-zoom");
			context.getInput().releaseKey(InputConstants.KEY_Z);
			context.waitTicks(5);
			float after = context.computeOnClient(this::fov);
			if (zoomed > fov / 3 || Math.abs(after - fov) > 0.01F) {
				throw new AssertionError("Zoom fov went " + fov + " -> " + zoomed + " -> " + after);
			}
			if (!smooth || context.computeOnClient(client -> client.options.smoothCamera)) {
				throw new AssertionError("Smooth zoom didn't turn smooth camera on and back off");
			}

			context.getInput().pressKey(InputConstants.KEY_B);
			context.waitTicks(5);
			this.expectShape(context, RenderShape.INVISIBLE, "after pressing B again");
			this.expectEntities(context, false);
		}
	}

	@SuppressWarnings("unchecked")
	private void resetLeftovers(ClientGameTestContext context, Kernel kernel) {
		ConfigSection section = kernel.config().section("builder-vision");
		context.runOnClient(client -> {
			for (String key : List.of("reveal", "fullbright", "time_fixed")) {
				((Setting<Boolean>) section.setting(key)).set(false);
			}
		});
	}

	private void expectShape(ClientGameTestContext context, RenderShape expected, String when) {
		for (BlockState state : new BlockState[] {Blocks.BARRIER.defaultBlockState(), Blocks.LIGHT.defaultBlockState(), Blocks.STRUCTURE_VOID.defaultBlockState()}) {
			RenderShape shape = context.computeOnClient(client -> state.getRenderShape());
			if (shape != expected) {
				throw new AssertionError(state + " renders as " + shape + " " + when);
			}
		}
	}

	private void expectEntities(ClientGameTestContext context, boolean shown) {
		boolean ghost = context.computeOnClient(client -> {
			for (Entity entity : client.level.entitiesForRendering()) {
				if (entity instanceof ArmorStand) {
					return !entity.isInvisibleTo(client.player);
				}
			}
			throw new AssertionError("The invisible armor stand never reached the client");
		});
		if (ghost != shown) {
			throw new AssertionError("Invisible armor stand shown as a ghost: " + ghost + ", expected " + shown);
		}
		int markers = context.computeOnClient(client -> {
			int count = 0;
			for (Entity entity : client.level.entitiesForRendering()) {
				if (entity instanceof ItemEntity && entity.getId() < 0) {
					count++;
				}
			}
			return count;
		});
		if (markers != (shown ? 2 : 0)) {
			throw new AssertionError("Expected " + (shown ? 2 : 0) + " floating markers over the armor stand and interaction, got " + markers);
		}
	}

	private long dayTime(Minecraft client) {
		//? if >=26.1 {
		return client.level.getOverworldClockTime();
		//?} else
		//return client.level.getDayTime();
	}

	private float fov(Minecraft client) {
		//? if >=26.1 {
		return McCameraUtil.main().getFov();
		//?} else {
		/*try {
			java.lang.reflect.Method getFov = net.minecraft.client.renderer.GameRenderer.class.getDeclaredMethod("getFov", net.minecraft.client.Camera.class, float.class, boolean.class);
			getFov.setAccessible(true);
			return (float) getFov.invoke(client.gameRenderer, McCameraUtil.main(), 1F, true);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("Couldn't read the fov", e);
		}
		*///?}
	}

	private int brightness(Path screenshot) {
		try {
			BufferedImage image = ImageIO.read(screenshot.toFile());
			long sum = 0;
			int count = 0;
			for (int y = 0; y < image.getHeight(); y += 8) {
				for (int x = 0; x < image.getWidth(); x += 8) {
					int rgb = image.getRGB(x, y);
					sum += ((rgb >> 16) & 0xFF) + ((rgb >> 8) & 0xFF) + (rgb & 0xFF);
					count++;
				}
			}
			return (int) (sum / (count * 3L));
		} catch (IOException e) {
			throw new AssertionError("Couldn't read " + screenshot, e);
		}
	}

	private void run(ClientGameTestContext context, Kernel kernel, String command) {
		context.runOnClient(client -> kernel.platform().client().commands().send(command));
	}
}
