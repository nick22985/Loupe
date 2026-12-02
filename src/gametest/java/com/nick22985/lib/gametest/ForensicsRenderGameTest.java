package com.nick22985.lib.gametest;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.Annotation;
import com.nick22985.forensics.api.BlockId;
import com.nick22985.forensics.api.Display;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.TimePrecision;
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.module.Services;
import com.nick22985.lib.platform.BlockPos;
import com.nick22985.lib.render.LineBatch;
import com.nick22985.lib.render.MeshBuilder;
import com.nick22985.lib.render.WorldLayer;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public class ForensicsRenderGameTest implements FabricClientGameTest {
	private static final String WORLD = "world";
	private static final int TIMEOUT = 200;
	private static final int CHAT_FADE = 220;
	private final Instant start = Instant.now().minus(1, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);

	@Override
	public void runTest(ClientGameTestContext context) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		Services services = kernel.services();
		context.runOnClient(client -> services.get(Sessions.class).clear(Sessions.SINGLEPLAYER));
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
			context.waitTicks(20);
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("fill -8 -64 6 8 -61 20 minecraft:stone");
			world.getServer().runCommand("fill -2 -63 8 2 -61 12 minecraft:air");
			context.waitTicks(5);
			context.runOnClient(client -> {
				client.player.getAbilities().flying = true;
				client.player.onUpdateAbilities();
			});
			world.getServer().runCommand("tp @a 0 -56 6 0 50");
			for (int i = 0; i < TIMEOUT && context.computeOnClient(client -> services.get(Sessions.class).active() == null); i++) {
				context.waitTicks(1);
			}
			List<Edit> edits = this.edits();
			Edit selected = context.computeOnClient(client -> {
				Sessions sessions = services.get(Sessions.class);
				sessions.addAll(sessions.server(), edits);
				sessions.annotate(sessions.server(), new Annotation(new BlockPos(1, -63, 9), WORLD, Instant.now(), "&cTunnel &fstarts here"));
				Session session = sessions.active();
				Edit edit = session.store().player("Griefer").get(4);
				services.get(Selection.class).select(session, edit);
				return edit;
			});
			if (selected.action() != Action.DESTROYED) {
				throw new AssertionError("Unexpected selection " + selected);
			}
			context.waitTicks(CHAT_FADE);
			context.takeScreenshot("forensics-render");

			this.layersBuild(context, kernel);
			this.run(context, kernel, "forensics display vectors off");
			this.run(context, kernel, "forensics display labels off");
			this.run(context, kernel, "forensics display hud off");
			if (this.layer(kernel, "forensics_vectors").visible() || this.layer(kernel, "forensics_labels").visible()) {
				throw new AssertionError("/forensics display <layer> off left the layer visible");
			}
			context.takeScreenshot("forensics-render-outlines");
			this.run(context, kernel, "forensics display vectors on");
			this.run(context, kernel, "forensics display labels");
			this.run(context, kernel, "forensics display hud on");
			this.run(context, kernel, "forensics display vectors creations on");
			this.run(context, kernel, "forensics display vectors length 1");
			this.run(context, kernel, "forensics config display.vectors_through_walls true");
			if (this.layer(kernel, "forensics_vectors").depthTest()) {
				throw new AssertionError("vectors_through_walls didn't turn off the depth test");
			}
			context.waitTicks(5);
			context.takeScreenshot("forensics-render-vectors");
			this.run(context, kernel, "forensics config display.vectors_through_walls reset");
			this.run(context, kernel, "forensics display vectors creations off");
			this.run(context, kernel, "forensics display vectors length 4");

			WorldLayer outlines = this.layer(kernel, "forensics_edits");
			long before = context.computeOnClient(client -> outlines.revision());
			this.run(context, kernel, "forensics redraw");
			if (context.computeOnClient(client -> outlines.revision()) == before) {
				throw new AssertionError("/forensics redraw didn't bump the revision");
			}
			this.run(context, kernel, "forensics display");
			if (context.computeOnClient(client -> services.get(Display.class).shown()) || this.layer(kernel, "forensics_edits").visible()) {
				throw new AssertionError("/forensics display didn't hide the drawings");
			}
			context.takeScreenshot("forensics-render-hidden");
			this.run(context, kernel, "forensics display on");
			if (!context.computeOnClient(client -> services.get(Display.class).shown())) {
				throw new AssertionError("/forensics display on didn't show the drawings");
			}
			this.run(context, kernel, "forensics config display.only_ores true");
			int ores = this.count(context, kernel);
			this.run(context, kernel, "forensics config display.only_ores reset");
			int all = this.count(context, kernel);
			if (ores >= all || ores == 0) {
				throw new AssertionError("only_ores drew " + ores + " of " + all + " lines");
			}
			context.computeOnClient(client -> {
				services.get(Sessions.class).active().store().clear();
				services.get(Sessions.class).active().annotations().clear();
				return null;
			});
		}
	}

	private List<Edit> edits() {
		List<Edit> out = new ArrayList<>();
		int second = 0;
		for (int z = 8; z <= 12; z++) {
			out.add(this.edit(second += 5, "Griefer", Action.DESTROYED, "minecraft:stone", 0, -62, z));
			out.add(this.edit(second += 5, "Griefer", Action.DESTROYED, "minecraft:stone", 0, -61, z));
		}
		out.add(this.edit(second += 20, "Griefer", Action.DESTROYED, "minecraft:diamond_ore", 1, -62, 12));
		out.add(this.edit(second += 5, "Griefer", Action.DESTROYED, "minecraft:diamond_ore", 2, -62, 12));
		out.add(this.edit(second += 5, "Griefer", Action.DESTROYED, "minecraft:diamond_ore", 2, -63, 12));
		out.add(this.edit(second += 5, "Griefer", Action.CREATED, "minecraft:torch", -1, -62, 10));
		out.add(this.edit(second += 120, "Griefer", Action.DESTROYED, "minecraft:deepslate_diamond_ore", -2, -63, 8));
		out.add(this.edit(second += 60, "Miner", Action.DESTROYED, "minecraft:stone", 2, -61, 8));
		out.add(this.edit(second += 5, "Miner", Action.DESTROYED, "minecraft:stone", 2, -61, 9));
		out.add(this.edit(second += 5, "Miner", Action.DESTROYED, "minecraft:emerald_ore", -2, -62, 11));
		out.add(this.edit(second + 5, "Miner", Action.REPLACED, "minecraft:dirt", -1, -61, 12));
		return out;
	}

	private Edit edit(int seconds, String player, Action action, String block, int x, int y, int z) {
		return new Edit(this.start.plusSeconds(seconds), TimePrecision.EXACT, player, action, BlockId.of(block), action == Action.REPLACED ? BlockId.of("minecraft:cobblestone") : null, new BlockPos(x, y, z), WORLD, "gametest", null);
	}

	private void layersBuild(ClientGameTestContext context, Kernel kernel) {
		for (String id : List.of("forensics_edits", "forensics_vectors", "forensics_labels", "forensics_annotations", "forensics_cursor")) {
			WorldLayer layer = this.layer(kernel, id);
			if (!layer.visible()) {
				throw new AssertionError(id + " isn't visible");
			}
			MeshBuilder mesh = new MeshBuilder();
			context.runOnClient(client -> layer.build(mesh));
			if (mesh.build().lines().isEmpty() && mesh.build().billboards().isEmpty()) {
				throw new AssertionError(id + " built an empty mesh");
			}
		}
	}

	private int count(ClientGameTestContext context, Kernel kernel) {
		WorldLayer layer = this.layer(kernel, "forensics_edits");
		return context.computeOnClient(client -> {
			layer.revision();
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
