package com.nick22985.lib.gametest;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.BlockId;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.QueryArea;
import com.nick22985.forensics.api.Reports;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.TimePrecision;
import com.nick22985.forensics.api.Timeline;
import com.nick22985.forensics.api.util.ReportUtil;
import com.nick22985.forensics.api.util.TimelineUtil;
import com.nick22985.forensics.reports.ReportWriter;
import com.nick22985.forensics.timeline.TimelinePlayer;
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.module.Services;
import com.nick22985.lib.platform.BlockPos;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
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

			this.run(context, kernel, "forensics timeline start");
			this.run(context, kernel, "forensics timeline step");
			this.expect(context, kernel, "before turning blocks off", "minecraft:stone", "minecraft:oak_planks", "minecraft:glass");
			this.run(context, kernel, "forensics timeline blocks off");
			this.expect(context, kernel, "after turning blocks off", AIR, AIR, AIR);
			this.run(context, kernel, "forensics timeline step");
			this.expect(context, kernel, "stepping with blocks off", AIR, AIR, AIR);
			if (context.computeOnClient(client -> this.player(services).position()) != 2) {
				throw new AssertionError("The replay didn't step with blocks off");
			}
			this.run(context, kernel, "forensics timeline blocks on");
			this.expect(context, kernel, "after turning blocks back on", "minecraft:stone", AIR, "minecraft:glass");
			this.run(context, kernel, "forensics timeline stop");

			this.run(context, kernel, "forensics timeline start");
			this.expect(context, kernel, "before turning Forensics off", AIR, "minecraft:oak_planks", "minecraft:glass");
			this.run(context, kernel, "forensics off");
			if (context.computeOnClient(client -> services.get(Timeline.class).active())) {
				throw new AssertionError("The replay kept running after /forensics off");
			}
			this.expect(context, kernel, "after turning Forensics off", AIR, AIR, AIR);
			this.run(context, kernel, "forensics timeline start");
			if (context.computeOnClient(client -> services.get(Timeline.class).active())) {
				throw new AssertionError("The replay started while Forensics was off");
			}
			this.run(context, kernel, "forensics on");

			this.run(context, kernel, "forensics edits remove Griefer");
			this.run(context, kernel, "forensics edits hide Alex");
			this.run(context, kernel, "forensics undo");
			this.run(context, kernel, "forensics undo");
			int restored = context.computeOnClient(client -> services.get(Sessions.class).active().store().size());
			if (restored != 3) {
				throw new AssertionError("/forensics undo brought back " + restored + " edits instead of 3");
			}

			this.run(context, kernel, "forensics file save timeline-base");
			context.runOnClient(client -> {
				Sessions sessions = services.get(Sessions.class);
				sessions.addAll(sessions.server(), List.of(this.edit(40, Action.DESTROYED, "minecraft:diamond_ore", null, new BlockPos(2, -60, 10))));
			});
			this.run(context, kernel, "forensics file diff timeline-base isolate");
			this.expectSize(context, services, 1, "after isolating the diff");
			this.run(context, kernel, "forensics undo");
			this.expectSize(context, services, 4, "after undoing the isolate");
			this.run(context, kernel, "forensics file share");
			String code = context.computeOnClient(client -> kernel.platform().client().system().clipboard());
			if (code == null || !code.startsWith("FSN2:")) {
				throw new AssertionError("/forensics file share didn't copy a code: " + code);
			}
			this.run(context, kernel, "forensics clear");
			this.expectSize(context, services, 0, "after clearing");
			this.run(context, kernel, "forensics file paste");
			this.expectSize(context, services, 4, "after pasting the share code");
			this.run(context, kernel, "forensics file delete timeline-base");

			this.run(context, kernel, "forensics report gt-report");
			context.waitTicks(20);
			Path folder = context.computeOnClient(client -> ((ReportWriter) services.get(Reports.class)).folder(Sessions.SINGLEPLAYER, "gt-report"));
			for (String file : List.of(ReportUtil.MARKDOWN, ReportUtil.CSV, ReportUtil.SCREENSHOT)) {
				if (!Files.isRegularFile(folder.resolve(file))) {
					throw new AssertionError("/forensics report didn't write " + file + " in " + folder);
				}
			}
			try {
				String markdown = Files.readString(folder.resolve(ReportUtil.MARKDOWN));
				if (!markdown.contains("![Screenshot](" + ReportUtil.SCREENSHOT + ")") || !markdown.contains("| Griefer | 4 |")) {
					throw new AssertionError("The report was missing its screenshot or player table:\n" + markdown);
				}
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}

			this.run(context, kernel, "forensics source logblock");
			this.run(context, kernel, "forensics area 3 1h -");
			if (!context.computeOnClient(client -> services.get(QueryArea.class).active())) {
				throw new AssertionError("/forensics area didn't mark the queried area");
			}
			context.takeScreenshot("forensics-area");
			this.run(context, kernel, "forensics area clear");
			this.run(context, kernel, "forensics source auto");

			this.run(context, kernel, "forensics timeline start");
			this.expect(context, kernel, "before the session went away", AIR, "minecraft:oak_planks", "minecraft:glass");
			context.runOnClient(client -> services.get(Sessions.class).clear(Sessions.SINGLEPLAYER));
			context.waitTicks(5);
			this.expect(context, kernel, "after the session went away", AIR, AIR, AIR);

			this.until(context, client -> services.get(Sessions.class).active() != null, "No session came back");
			List<Edit> items = List.of(
				this.edit(10, Action.CREATED, "minecraft:stone", null, PLACED),
				this.item(15, Action.DROPPED, new BlockPos(0, -60, 8)),
				this.edit(20, Action.DESTROYED, "minecraft:oak_planks", null, BROKEN),
				this.item(25, Action.PICKED_UP, new BlockPos(2, -60, 8)));
			context.runOnClient(client -> {
				Sessions sessions = services.get(Sessions.class);
				sessions.addAll(sessions.server(), items);
			});
			context.waitTicks(5);
			this.run(context, kernel, "forensics timeline start");
			this.expectSteps(context, services, 4, "with items on");
			this.run(context, kernel, "forensics timeline step 2");
			this.expectGround(context, services, 1, "after the drop");
			context.takeScreenshot("forensics-timeline-dropped");
			this.run(context, kernel, "forensics timeline step 2");
			this.expectGround(context, services, 0, "after the pickup");
			if (context.computeOnClient(client -> TimelineUtil.pickedFrom(this.player(services).steps(), 3)) == null) {
				throw new AssertionError("The pickup wasn't matched to its drop");
			}
			context.takeScreenshot("forensics-timeline-picked-up");
			this.run(context, kernel, "forensics timeline items off");
			this.expectSteps(context, services, 2, "with items off");
			this.run(context, kernel, "forensics timeline items on");
			this.expectSteps(context, services, 4, "with items back on");
			this.run(context, kernel, "forensics timeline stop");
			context.runOnClient(client -> services.get(Sessions.class).clear(Sessions.SINGLEPLAYER));
		}
	}

	private void expectSteps(ClientGameTestContext context, Services services, int expected, String when) {
		int size = context.computeOnClient(client -> this.player(services).size());
		if (size != expected) {
			throw new AssertionError("The timeline had " + size + " steps " + when + ", expected " + expected);
		}
	}

	private void expectGround(ClientGameTestContext context, Services services, int expected, String when) {
		int size = context.computeOnClient(client -> TimelineUtil.onGround(this.player(services).steps(), this.player(services).position()).size());
		if (size != expected) {
			throw new AssertionError(size + " items were on the ground " + when + ", expected " + expected);
		}
	}

	private Edit item(int seconds, Action action, BlockPos pos) {
		return new Edit(this.start.plusSeconds(seconds), TimePrecision.EXACT, "Griefer", action, BlockId.of("minecraft:diamond"), null, pos, WORLD, "gametest", "x3");
	}

	private void expectSize(ClientGameTestContext context, Services services, int expected, String when) {
		int size = context.computeOnClient(client -> services.get(Sessions.class).active().store().size());
		if (size != expected) {
			throw new AssertionError("The session had " + size + " edits " + when + ", expected " + expected);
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
