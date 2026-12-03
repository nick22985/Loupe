package com.nick22985.lib.gametest;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.ServerProfiles;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.Sources;
import com.nick22985.forensics.api.TimePrecision;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.module.Services;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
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
public class CoreProtectGameTest implements FabricClientGameTest {
	private static final String PLAYER = "Griefer";
	private static final int EDITS = 8;
	private static final int TIMEOUT = 400;

	@Override
	public void runTest(ClientGameTestContext context) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		Services services = kernel.services();
		this.forget(services.get(ServerProfiles.class).path(Sessions.SINGLEPLAYER));
		FakeLogServer co = new FakeLogServer("co", this::reply);
		context.runOnClient(client -> services.get(Sessions.class).clear(Sessions.SINGLEPLAYER));
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
			context.waitTicks(20);
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runOnServer(co::install);
			context.waitTicks(20);

			this.until(context, client -> {
				LogSource active = services.get(Sources.class).active();
				return active != null && active.id().equals("coreprotect");
			}, "CoreProtect was never detected");
			if (!Files.isRegularFile(services.get(ServerProfiles.class).path(Sessions.SINGLEPLAYER))) {
				throw new AssertionError("Auto-detect didn't save the server profile");
			}

			this.run(context, kernel, "co l u:" + PLAYER);
			this.until(context, client -> this.size(services) == EDITS, "The store never filled from two CoreProtect pages");
			if (!co.received().contains("l 2")) {
				throw new AssertionError("Auto paging never asked for page 2: " + co.received());
			}
			if (!this.chatContains(context, "[tp]")) {
				throw new AssertionError("CoreProtect lines weren't rewritten with a [tp] link");
			}
			boolean relative = context.computeOnClient(client -> services.get(Sessions.class).active().store().edits().stream().allMatch(edit -> edit.precision() == TimePrecision.RELATIVE));
			if (!relative) {
				throw new AssertionError("CoreProtect edits should have relative times");
			}
			context.takeScreenshot("coreprotect-chat");
			boolean items = context.computeOnClient(client -> services.get(Sessions.class).active().store().edits().stream()
				.anyMatch(edit -> edit.action() == Action.DROPPED && edit.extra().equals("x5") && edit.block().path().equals("stone_axe")));
			if (!items) {
				throw new AssertionError("A CoreProtect item row didn't become a dropped edit");
			}
			this.run(context, kernel, "forensics screen edits");
			context.waitTicks(10);
			context.takeScreenshot("coreprotect-items");
			context.runOnClient(client -> kernel.platform().client().screens().closeAll());

			this.run(context, kernel, "forensics cursor next");
			Edit selected = context.computeOnClient(client -> services.get(Selection.class).edit());
			if (selected == null || !selected.player().equals(PLAYER)) {
				throw new AssertionError("/forensics cursor next selected " + selected);
			}
			co.clear();
			this.run(context, kernel, "forensics pre");
			this.until(context, client -> co.last() != null, "/forensics pre never queried");
			if (!co.last().startsWith("l u:" + PLAYER + " t:")) {
				throw new AssertionError("/forensics pre sent " + co.last());
			}
			this.run(context, kernel, "forensics cancel");
			co.clear();
			this.run(context, kernel, "forensics post");
			this.until(context, client -> co.last() != null, "/forensics post never queried");
			if (!co.last().startsWith("l u:" + PLAYER + " t:")) {
				throw new AssertionError("/forensics post sent " + co.last());
			}
			this.run(context, kernel, "forensics cancel");

			this.run(context, kernel, "forensics ratio " + PLAYER);
			if (!this.chatContains(context, "CoreProtect doesn't support that query.")) {
				throw new AssertionError("/forensics ratio should say CoreProtect can't sum");
			}
			this.run(context, kernel, "forensics servertime");
			if (!this.chatContains(context, "CoreProtect doesn't support")) {
				throw new AssertionError("/forensics servertime should say CoreProtect can't probe");
			}
			if (this.chatContains(context, "Unknown") || this.chatContains(context, "forensics.forensics")) {
				throw new AssertionError("A command failed or a message wasn't translated: " + context.computeOnClient(this::chat));
			}
			this.run(context, kernel, "forensics edits remove " + PLAYER);
		}
	}

	private List<String> reply(String args) {
		List<String> lines = new ArrayList<>();
		if (args.equals("l u:" + PLAYER)) {
			lines.add("----- CoreProtect Lookup Results -----");
			lines.add("0.50/h ago - " + PLAYER + " broke diamond_ore.");
			lines.add("                 ^ (x10/y-60/z10/world)");
			lines.add("0.48/h ago - " + PLAYER + " broke diamond_ore.");
			lines.add("^ (x11/y-60/z10/world)");
			lines.add("0.40/h ago - " + PLAYER + " broke stone.");
			lines.add("^ (x12/y-60/z10/world)");
			lines.add("Page 1/2. View older data by typing \"/co l <page>\".");
		} else if (args.equals("l 2")) {
			lines.add("----- CoreProtect Lookup Results -----");
			lines.add("0.30/h ago - " + PLAYER + " placed torch.");
			lines.add("^ (x13/y-60/z10/world)");
			lines.add("0.20/h ago - " + PLAYER + " broke deepslate_diamond_ore.");
			lines.add("^ (x20/y-60/z10/world)");
			lines.add("0.10/h ago - " + PLAYER + " killed zombie.");
			lines.add("^ (x21/y-60/z10/world)");
			lines.add("0.08/h ago - " + PLAYER + " removed x64 diamond.");
			lines.add("^ (x22/y-60/z10/world) (a:container)");
			lines.add("0.05/h ago - " + PLAYER + " dropped x5 stone_axe.");
			lines.add("^ (x23/y-60/z10/world) (a:item)");
			lines.add("Page 2/2. View older data by typing \"/co l <page>\".");
		} else {
			lines.add("CoreProtect - No results found.");
		}
		return lines;
	}

	private int size(Services services) {
		Session session = services.get(Sessions.class).active();
		return session == null ? -1 : session.store().size();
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
