package com.nick22985.lib.gametest;

import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.net.RawPayload;
import com.nick22985.lib.fabric.util.McIdUtil;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.render.LineBatch;
import com.nick22985.lib.render.MeshBuilder;
import com.nick22985.lib.render.WorldLayer;
import java.nio.charset.StandardCharsets;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public class BuilderCuiGameTest implements FabricClientGameTest {
	private static final String LAYER = "builder_selection";
	private static final int CHAT_FADE = 220;

	@Override
	public void runTest(ClientGameTestContext context) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
			context.waitTicks(20);
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("fill -8 -61 -8 8 -61 8 minecraft:stone");
			world.getServer().runCommand("tp @a -6 -56 -6 -45 30");
			context.waitTicks(10);
			if (this.visible(context, kernel)) {
				throw new AssertionError("The selection layer is visible with no selection");
			}

			this.chat(world, context, "First position set to (0, -60, 0) (1).");
			this.chat(world, context, "Second position set to (4, -57, 6) (140).");
			this.expectLines(context, kernel, "a chat cuboid");
			this.chat(world, context, "Selection cleared.");
			if (this.visible(context, kernel)) {
				throw new AssertionError("'Selection cleared.' left the selection drawn");
			}

			this.chat(world, context, "Cylindrical selector: Left click=center, right click to extend");
			this.chat(world, context, "Starting a new cylindrical selection at (2, -59, 3).");
			this.chat(world, context, "Radius set to 3/2 blocks. (75).");
			this.expectLines(context, kernel, "a chat cylinder");
			this.chat(world, context, "Selection cleared.");

			this.chat(world, context, "2D polygon selector: Left/right click to add a point.");
			this.chat(world, context, "Starting a new polygon at (0, -60, 0).");
			this.chat(world, context, "Added point #2 at (5, -58, 0).");
			this.chat(world, context, "Added point #3 at (2, -60, 5).");
			this.expectLines(context, kernel, "a chat polygon");
			this.chat(world, context, "Selection cleared.");

			this.cui(world, context, "s|cuboid");
			this.cui(world, context, "p|0|-2|-60|-2|0");
			this.cui(world, context, "p|1|3|-56|4|0");
			this.expectLines(context, kernel, "a CUI cuboid");
			this.chat(world, context, "Selection cleared.");
			if (!this.visible(context, kernel)) {
				throw new AssertionError("Chat was parsed after the server sent CUI data");
			}
			this.cui(world, context, "s|ellipsoid");
			this.cui(world, context, "e|0|1|-58|1");
			this.cui(world, context, "e|1|4|2|3");
			this.expectLines(context, kernel, "a CUI ellipsoid");
			this.cui(world, context, "+s|cuboid|extra");
			this.cui(world, context, "+col|ff0000cc|00ff00cc|0000ffcc|ffff00cc");
			this.cui(world, context, "+p|0|-6|-60|4|0");
			this.cui(world, context, "+p|1|-5|-59|5|0");
			int both = this.lines(context, kernel);
			this.cui(world, context, "+s");
			if (this.lines(context, kernel) >= both) {
				throw new AssertionError("'+s' didn't remove the multi region");
			}

			this.run(context, kernel, "cui toggle");
			if (this.visible(context, kernel)) {
				throw new AssertionError("/cui toggle didn't hide the selection");
			}
			this.run(context, kernel, "cui toggle");
			this.cui(world, context, "s|cuboid");
			this.cui(world, context, "p|0|-2|-60|-2|0");
			this.cui(world, context, "p|1|3|-56|4|0");
			context.waitTicks(CHAT_FADE);
			context.takeScreenshot("builder-cui");
			this.run(context, kernel, "cui clear");
			if (this.visible(context, kernel)) {
				throw new AssertionError("/cui clear left the selection drawn");
			}
		}
	}

	private void chat(TestSingleplayerContext world, ClientGameTestContext context, String message) {
		world.getServer().runCommand("tellraw @a \"" + message + "\"");
		context.waitTicks(2);
	}

	private void cui(TestSingleplayerContext world, ClientGameTestContext context, String message) {
		RawPayload payload = new RawPayload(new CustomPacketPayload.Type<>(McIdUtil.parse("worldedit:cui")), message.getBytes(StandardCharsets.UTF_8));
		world.getServer().runOnServer(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				ServerPlayNetworking.send(player, payload);
			}
		});
		context.waitTicks(2);
	}

	private void expectLines(ClientGameTestContext context, Kernel kernel, String what) {
		if (!this.visible(context, kernel)) {
			throw new AssertionError("The selection layer isn't visible after " + what);
		}
		if (this.lines(context, kernel) == 0) {
			throw new AssertionError("The selection layer drew nothing for " + what);
		}
	}

	private boolean visible(ClientGameTestContext context, Kernel kernel) {
		WorldLayer layer = this.layer(kernel, LAYER);
		return context.computeOnClient(client -> layer.visible());
	}

	private int lines(ClientGameTestContext context, Kernel kernel) {
		WorldLayer layer = this.layer(kernel, LAYER);
		return context.computeOnClient(client -> {
			MeshBuilder mesh = new MeshBuilder();
			layer.build(mesh);
			int lines = 0;
			for (LineBatch batch : mesh.build().lines()) {
				lines += batch.count();
			}
			return lines;
		});
	}

	private WorldLayer layer(Kernel kernel, String id) {
		return kernel.registries().get(WorldLayer.REGISTRY).get(id).orElseThrow(() -> new AssertionError("No world layer " + id));
	}

	private void run(ClientGameTestContext context, Kernel kernel, String command) {
		context.runOnClient(client -> kernel.platform().client().commands().send(command));
		context.waitTicks(10);
	}
}
