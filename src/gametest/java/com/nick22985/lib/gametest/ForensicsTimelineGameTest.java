package com.nick22985.lib.gametest;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.BlockId;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.TimePrecision;
import com.nick22985.forensics.api.Timeline;
import com.nick22985.forensics.timeline.TimelinePlayer;
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.module.Services;
import com.nick22985.lib.platform.BlockPos;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public class ForensicsTimelineGameTest implements FabricClientGameTest {
	private static final String WORLD = "world";
	private static final int TIMEOUT = 200;
	private static final String AIR = "minecraft:air";
	private static final BlockPos PLACED = new BlockPos(-1, -60, 10);
	private static final BlockPos BROKEN = new BlockPos(0, -60, 10);
	private static final BlockPos SWAPPED = new BlockPos(1, -60, 10);
	private final Instant start = Instant.now().truncatedTo(ChronoUnit.SECONDS).minusSeconds(600);

	@Override
	public void runTest(ClientGameTestContext context) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		Services services = kernel.services();
		context.runOnClient(client -> services.get(Sessions.class).clear(Sessions.SINGLEPLAYER));
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
			context.waitTicks(20);
			world.getServer().runCommand("gamemode creative @a");
			context.runOnClient(client -> {
				client.player.getAbilities().flying = true;
				client.player.onUpdateAbilities();
			});
			world.getServer().runCommand("tp @a 0 -57 6 0 35");
			this.until(context, client -> services.get(Sessions.class).active() != null, "No session became active");
			List<Edit> edits = List.of(
				this.edit(10, Action.CREATED, "minecraft:stone", null, PLACED),
				this.edit(20, Action.DESTROYED, "minecraft:oak_planks", null, BROKEN),
				this.edit(30, Action.REPLACED, "minecraft:glass", "minecraft:gold_block", SWAPPED));
			context.runOnClient(client -> {
				Sessions sessions = services.get(Sessions.class);
				sessions.addAll(sessions.server(), edits);
			});
			context.waitTicks(5);

			this.run(context, kernel, "forensics timeline start");
			this.expect(context, kernel, "after start", AIR, "minecraft:oak_planks", "minecraft:glass");
			this.run(context, kernel, "forensics timeline step");
			this.expect(context, kernel, "after one step", "minecraft:stone", "minecraft:oak_planks", "minecraft:glass");
			this.run(context, kernel, "forensics timeline step 2");
			this.expect(context, kernel, "at the end", "minecraft:stone", AIR, "minecraft:gold_block");
			context.takeScreenshot("forensics-timeline-world");
			this.run(context, kernel, "forensics timeline back 3");
			this.expect(context, kernel, "after stepping back", AIR, "minecraft:oak_planks", "minecraft:glass");

			this.run(context, kernel, "forensics timeline speed 20");
			this.run(context, kernel, "forensics timeline play");
			this.until(context, client -> this.player(services).position() == 3 && !this.player(services).playing(), "Playback never reached the last edit");
			this.expect(context, kernel, "after playing", "minecraft:stone", AIR, "minecraft:gold_block");

			this.run(context, kernel, "forensics timeline seek 1");
			this.run(context, kernel, "forensics screen timeline");
			context.waitTicks(10);
			context.takeScreenshot("forensics-timeline-tab");
			context.runOnClient(client -> kernel.platform().client().screens().closeAll());

			this.run(context, kernel, "forensics timeline stop");
			if (context.computeOnClient(client -> services.get(Timeline.class).active())) {
				throw new AssertionError("The timeline kept running after /forensics timeline stop");
			}
			this.expect(context, kernel, "after stop", AIR, AIR, AIR);

			this.run(context, kernel, "forensics edits remove Griefer");
			this.run(context, kernel, "forensics edits hide Alex");
			this.run(context, kernel, "forensics undo");
			this.run(context, kernel, "forensics undo");
			int restored = context.computeOnClient(client -> services.get(Sessions.class).active().store().size());
			if (restored != 3) {
				throw new AssertionError("/forensics undo brought back " + restored + " edits instead of 3");
			}
		}
	}

	private TimelinePlayer player(Services services) {
		return (TimelinePlayer) services.get(Timeline.class);
	}

	private Edit edit(int seconds, Action action, String block, String replacedBy, BlockPos pos) {
		return new Edit(this.start.plusSeconds(seconds), TimePrecision.EXACT, "Griefer", action, BlockId.of(block), replacedBy == null ? null : BlockId.of(replacedBy), pos, WORLD, "gametest", null);
	}

	private void expect(ClientGameTestContext context, Kernel kernel, String when, String placed, String broken, String swapped) {
		List<String> expected = List.of(placed, broken, swapped);
		List<String> actual = context.computeOnClient(client -> List.of(this.block(kernel, PLACED), this.block(kernel, BROKEN), this.block(kernel, SWAPPED)));
		if (!expected.equals(actual)) {
			throw new AssertionError("Blocks " + when + " were " + actual + ", expected " + expected);
		}
	}

	private String block(Kernel kernel, BlockPos pos) {
		return kernel.platform().client().world().clientBlock(pos).blockId();
	}

	private void run(ClientGameTestContext context, Kernel kernel, String command) {
		context.runOnClient(client -> kernel.platform().client().commands().send(command));
		context.waitTicks(10);
	}

	private void until(ClientGameTestContext context, Predicate<Minecraft> check, String failure) {
		for (int i = 0; i < TIMEOUT; i++) {
			if (context.computeOnClient(check::test)) {
				return;
			}
			context.waitTicks(1);
		}
		throw new AssertionError(failure);
	}
}
