package com.nick22985.lib.gametest;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.OreIndex;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.ServerClock;
import com.nick22985.forensics.api.ServerProfiles;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.SessionFiles;
import com.nick22985.forensics.api.Sources;
import com.nick22985.forensics.api.query.QueryDriver;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.module.Services;
import com.nick22985.lib.render.WorldLayer;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public class ForensicsGameTest implements FabricClientGameTest {
	private static final String PLAYER = "Griefer";
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm:ss").withZone(ZoneOffset.UTC);
	private static final int EDITS = 9;
	private static final int DEPOSITS = 3;
	private static final int TIMEOUT = 400;
	private final Instant start = Instant.now().minus(2, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);

	@Override
	public void runTest(ClientGameTestContext context) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		Services services = kernel.services();
		this.forget(services.get(ServerProfiles.class).path(Sessions.SINGLEPLAYER));
		FakeLogServer lb = new FakeLogServer("lb", this::reply);
		context.runOnClient(client -> services.get(Sessions.class).clear(Sessions.SINGLEPLAYER));
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
			context.waitTicks(20);
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runOnServer(lb::install);
			context.waitTicks(20);

			this.until(context, client -> {
				LogSource active = services.get(Sources.class).active();
				return active != null && active.id().equals("logblock");
			}, "LogBlock was never detected");
			this.until(context, client -> services.get(ServerClock.class).probed() != null, "The server time probe never finished");
			ZoneOffset offset = context.computeOnClient(client -> services.get(ServerClock.class).probed());
			if (offset.getTotalSeconds() != 0) {
				throw new AssertionError("Probed offset was " + offset);
			}
			if (!Files.isRegularFile(services.get(ServerProfiles.class).path(Sessions.SINGLEPLAYER))) {
				throw new AssertionError("Auto-detect didn't save the server profile");
			}

			this.run(context, kernel, "lb player " + PLAYER + " coords");
			this.until(context, client -> this.size(services) == EDITS, "The store never filled from two pages");
			if (!lb.received().contains("page 2")) {
				throw new AssertionError("Auto paging never asked for page 2: " + lb.received());
			}
			if (!this.chatContains(context, "[tp]")) {
				throw new AssertionError("Edit lines weren't rewritten with a [tp] link");
			}
			context.takeScreenshot("forensics-chat");

			this.run(context, kernel, "forensics pick 10 -60 10 " + this.start.toEpochMilli() + " " + PLAYER);
			Edit selected = context.computeOnClient(client -> services.get(Selection.class).edit());
			if (selected == null || selected.pos().x() != 10 || !selected.time().equals(this.start)) {
				throw new AssertionError("/forensics pick selected " + selected);
			}
			this.run(context, kernel, "forensics tp");
			this.until(context, client -> client.player != null && Math.abs(client.player.getX() - 10.5) < 0.6 && Math.abs(client.player.getZ() - 10.5) < 0.6, "/forensics tp didn't move the player");
			this.run(context, kernel, "forensics cursor next");
			Edit next = context.computeOnClient(client -> services.get(Selection.class).edit());
			if (next == null || next.equals(selected)) {
				throw new AssertionError("/forensics cursor next stayed on " + next);
			}
			this.run(context, kernel, "forensics select 1");

			int deposits = context.computeOnClient(client -> services.get(OreIndex.class).deposits(services.get(Sessions.class).active()).size());
			if (deposits != DEPOSITS) {
				throw new AssertionError("Expected " + DEPOSITS + " deposits but found " + deposits);
			}
			this.run(context, kernel, "forensics ore");

			this.run(context, kernel, "forensics ratio " + PLAYER);
			this.until(context, client -> this.chat(client).stream().anyMatch(line -> line.contains("50.0:1")), "/forensics ratio never printed 50.0:1");
			if (lb.received().stream().noneMatch(args -> args.contains("sum blocks"))) {
				throw new AssertionError("/forensics ratio never sent a sum query");
			}
			context.takeScreenshot("forensics-ratio");
			this.run(context, kernel, "forensics insight " + PLAYER);
			if (!this.chatContains(context, "X-ray insight for " + PLAYER)) {
				throw new AssertionError("/forensics insight didn't print a summary");
			}

			this.until(context, client -> !services.get(QueryDriver.class).busy(), "The ratio lookup never finished");
			lb.clear();
			this.run(context, kernel, "lb page 150");
			this.until(context, client -> lb.received().contains("page 151"), "Typing a page past the page limit didn't fetch the next page");
			this.until(context, client -> !services.get(QueryDriver.class).busy(), "Paging from page 150 never finished");
			lb.clear();
			this.run(context, kernel, "forensics page 150");
			this.until(context, client -> lb.received().equals(List.of("page 150", "page 151")), "/forensics page didn't fetch from page 150 on");
			this.until(context, client -> !services.get(QueryDriver.class).busy(), "/forensics page never finished");

			this.run(context, kernel, "forensics pick 10 -60 10 " + this.start.toEpochMilli() + " " + PLAYER);
			lb.clear();
			this.run(context, kernel, "forensics pre 5");
			this.until(context, client -> lb.last() != null, "/forensics pre never queried");
			if (!lb.last().startsWith("player " + PLAYER + " before ") || !lb.last().endsWith("limit 5")) {
				throw new AssertionError("/forensics pre sent " + lb.last());
			}
			this.run(context, kernel, "forensics config query.pre_post_count 12");
			lb.clear();
			this.run(context, kernel, "forensics post");
			this.until(context, client -> lb.last() != null, "/forensics post never queried");
			if (!lb.last().startsWith("player " + PLAYER + " since ") || !lb.last().endsWith("limit 12")) {
				throw new AssertionError("/forensics post after config sent " + lb.last());
			}
			this.run(context, kernel, "forensics config query.pre_post_count reset");
			this.run(context, kernel, "forensics cancel");

			this.run(context, kernel, "forensics anno add Look here");
			int notes = context.computeOnClient(client -> services.get(Sessions.class).active().annotations().size());
			if (notes != 1) {
				throw new AssertionError("/forensics anno add left " + notes + " annotations");
			}
			this.run(context, kernel, "forensics anno list");

			this.forget(services.get(SessionFiles.class).path(Sessions.SINGLEPLAYER, "gametest"));
			this.run(context, kernel, "forensics file save gametest");
			this.run(context, kernel, "forensics edits remove " + PLAYER);
			if (this.size(context, services) != 0) {
				throw new AssertionError("/forensics edits remove left edits behind");
			}
			this.run(context, kernel, "forensics file load gametest");
			this.until(context, client -> this.size(services) == EDITS, "/forensics file load didn't restore the edits");
			this.run(context, kernel, "forensics file list");

			this.run(context, kernel, "forensics calc 2+3*4");
			if (!this.chatContains(context, "2+3*4 = 14")) {
				throw new AssertionError("/forensics calc didn't print 14");
			}
			this.run(context, kernel, "forensics filter add " + PLAYER);
			this.run(context, kernel, "forensics filter clear");
			this.run(context, kernel, "forensics window 1h");
			this.run(context, kernel, "forensics window clear");
			this.run(context, kernel, "forensics edits hide " + PLAYER);
			this.run(context, kernel, "forensics edits show " + PLAYER);
			this.run(context, kernel, "forensics source logblock");
			this.until(context, client -> !services.get(ServerClock.class).probing(), "The probe after /forensics source never finished");
			this.run(context, kernel, "forensics servertime");
			this.until(context, client -> this.chat(client).stream().anyMatch(line -> line.startsWith("The server clock looks like UTC")), "/forensics servertime never answered");
			this.run(context, kernel, "forensics help");
			context.waitTicks(10);
			context.takeScreenshot("forensics-help");
			if (this.chatContains(context, "Unknown") || this.chatContains(context, "forensics.forensics.")) {
				throw new AssertionError("A command failed or a message wasn't translated: " + context.computeOnClient(this::chat));
			}
			this.run(context, kernel, "forensics clear");
			this.run(context, kernel, "forensics off");
			this.run(context, kernel, "lb player " + PLAYER + " coords");
			context.waitTicks(20);
			if (this.size(context, services) != 0) {
				throw new AssertionError("Forensics read a lookup while it was off");
			}
			boolean linked = context.computeOnClient(client -> this.chat(client).stream().takeWhile(line -> !line.startsWith("Forensics is off")).anyMatch(line -> line.contains("[tp]")));
			if (linked || !this.chatContains(context, PLAYER + " destroyed diamond_ore at 10:-60:10")) {
				throw new AssertionError("Forensics changed chat while it was off: " + context.computeOnClient(this::chat));
			}
			if (context.computeOnClient(client -> this.layer(kernel, "forensics_edits").visible())) {
				throw new AssertionError("Edits were still drawn while Forensics was off");
			}
			this.run(context, kernel, "forensics on");
			this.run(context, kernel, "lb player " + PLAYER + " coords");
			this.until(context, client -> this.size(services) == EDITS, "Forensics didn't read lookups after it was turned back on");
			this.run(context, kernel, "forensics file delete gametest");
		}
	}

	private WorldLayer layer(Kernel kernel, String id) {
		return kernel.registries().get(WorldLayer.REGISTRY).get(id).orElseThrow(() -> new AssertionError("No world layer " + id));
	}

	private List<String> reply(String args) {
		List<String> lines = new ArrayList<>();
		if (args.equals("coords limit 1")) {
			lines.add("Block changes:");
			lines.add("(1) " + TIME.format(Instant.now()) + " Probe destroyed stone at 0:-60:0");
		} else if (args.contains("sum blocks")) {
			lines.add("Created - Destroyed - Block");
			lines.add("0 - 120 - stone");
			lines.add("0 - 30 - deepslate");
			lines.add("0 - 2 - diamond_ore");
			lines.add("0 - 1 - deepslate_diamond_ore");
		} else if (args.equals("player " + PLAYER + " coords")) {
			lines.add("Block changes:");
			lines.add(this.line(1, 0, "destroyed diamond_ore", 10, 10));
			lines.add(this.line(2, 20, "destroyed diamond_ore", 11, 10));
			lines.add(this.line(3, 40, "destroyed diamond_ore", 11, 10).replace(":-60:", ":-59:"));
			lines.add(this.line(4, 50, "destroyed stone", 12, 10));
			lines.add(this.line(5, 55, "destroyed stone", 13, 10));
			lines.add("Page 1/2");
		} else if (args.equals("page 2")) {
			lines.add(this.line(6, 60, "created torch", 14, 10));
			lines.add(this.line(7, 180, "destroyed diamond_ore", 20, 10));
			lines.add(this.line(8, 200, "destroyed diamond_ore", 21, 11));
			lines.add(this.line(9, 360, "destroyed deepslate_diamond_ore", 30, 10));
			lines.add("Page 2/2");
		} else if (args.equals("page 150")) {
			lines.add("Page 150/151");
		} else if (args.equals("page 151")) {
			lines.add("Page 151/151");
		} else {
			lines.add("No results found.");
		}
		return lines;
	}

	private String line(int number, int seconds, String change, int x, int z) {
		return "(" + number + ") " + TIME.format(this.start.plusSeconds(seconds)) + " " + PLAYER + " " + change + " at " + x + ":-60:" + z;
	}

	private int size(Services services) {
		Session session = services.get(Sessions.class).active();
		return session == null ? -1 : session.store().size();
	}

	private int size(ClientGameTestContext context, Services services) {
		return context.computeOnClient(client -> this.size(services));
	}

	private void run(ClientGameTestContext context, Kernel kernel, String command) {
		context.runOnClient(client -> kernel.platform().client().commands().send(command));
		context.waitTicks(15);
	}

	private void until(ClientGameTestContext context, Predicate<Minecraft> check, String failure) {
		for (int i = 0; i < TIMEOUT; i++) {
			if (context.computeOnClient(check::test)) {
				return;
			}
			context.waitTicks(1);
		}
		throw new AssertionError(failure + "; chat was " + context.computeOnClient(this::chat));
	}

	private boolean chatContains(ClientGameTestContext context, String text) {
		return context.computeOnClient(client -> this.chat(client).stream().anyMatch(line -> line.contains(text)));
	}

	private List<String> chat(Minecraft client) {
		//? if >=26.2 {
		ChatComponent chat = client.gui.hud.getChat();
		//?} else
		//ChatComponent chat = client.gui.getChat();
		List<String> lines = new ArrayList<>();
		try {
			Field field = ChatComponent.class.getDeclaredField("allMessages");
			field.setAccessible(true);
			for (Object message : (List<?>) field.get(chat)) {
				Method content = message.getClass().getMethod("content");
				lines.add(((Component) content.invoke(message)).getString());
			}
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("Couldn't read the chat", e);
		}
		return lines;
	}

	private void forget(Path path) {
		try {
			Files.deleteIfExists(path);
		} catch (IOException e) {
			throw new AssertionError("Couldn't delete " + path, e);
		}
	}
}
