package com.nick22985.lib.gametest;

import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.forensics.api.Lookup;
import com.nick22985.forensics.api.Lookups;
import com.nick22985.forensics.api.PlayerColours;
import com.nick22985.forensics.api.PlayerFilter;
import com.nick22985.forensics.api.QueryArea;
import com.nick22985.forensics.api.ServerClock;
import com.nick22985.forensics.api.ServerProfiles;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.SessionFiles;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.Sources;
import com.nick22985.forensics.api.Undo;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.forensics.api.source.PackException;
import com.nick22985.forensics.screens.ForensicsScreen;
import com.nick22985.forensics.screens.HudEditScreen;
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.module.Services;
import com.nick22985.lib.ui.UiScreen;
import com.nick22985.lib.ui.Widget;
import com.nick22985.lib.ui.WidgetGroup;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.MultiDropdown;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public class ForensicsScreenGameTest implements FabricClientGameTest {
	private static final String PLAYER = "Griefer";
	private static final String KEY = "forensics.forensics-screens.";
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm:ss").withZone(ZoneOffset.UTC);
	private static final int EDITS = 7;
	private static final int TIMEOUT = 400;
	private final Instant start = Instant.now().minus(2, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);

	@Override
	public void runTest(ClientGameTestContext context) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		Services services = kernel.services();
		this.forget(services.get(ServerProfiles.class).path(Sessions.SINGLEPLAYER));
		this.forget(services.get(SessionFiles.class).path(Sessions.SINGLEPLAYER, "screens"));
		FakeLogServer lb = new FakeLogServer("lb", this::reply);
		context.runOnClient(client -> services.get(Sessions.class).clear(Sessions.SINGLEPLAYER));
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
			context.waitTicks(20);
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runOnServer(lb::install);
			context.waitTicks(20);
			this.until(context, client -> {
				LogSource active = services.get(Sources.class).active();
				return active != null && active.id().equals("logblock") && !services.get(ServerClock.class).probing();
			}, "LogBlock was never detected");
			String joined = context.computeOnClient(client -> services.get(Sessions.class).server());
			context.runOnClient(client -> services.get(Sessions.class).server(null));
			this.open(context, kernel, "edits");
			context.runOnClient(client -> services.get(PlayerColours.class).set("Nobody", 0xFF123456));
			context.waitTicks(5);
			context.runOnClient(client -> {
				kernel.platform().client().screens().closeAll();
				services.get(Sessions.class).server(joined);
			});
			this.run(context, kernel, "lb player " + PLAYER + " coords");
			this.until(context, client -> this.size(services) == EDITS, "The store never filled");
			this.run(context, kernel, "lb player Helper coords");
			this.until(context, client -> this.size(services) == EDITS + 2, "The second player's edits never arrived");
			this.run(context, kernel, "forensics select 2");
			this.run(context, kernel, "forensics anno add &eLook here");
			this.run(context, kernel, "forensics file save screens");

			for (String tab : kernel.registries().get(ForensicsTab.REGISTRY).ids()) {
				this.open(context, kernel, tab);
				if (tab.equals("sources")) {
					this.press(context, "sources.examples");
					context.waitTicks(5);
				}
				context.takeScreenshot("screen-" + tab);
			}

			this.open(context, kernel, "lookup");
			this.press(context, "lookup.go");
			context.waitTicks(40);
			String sent = context.computeOnClient(client -> {
				List<Lookup> recent = services.get(Lookups.class).recent();
				return recent.isEmpty() ? "" : recent.get(0).command();
			});
			if (!sent.startsWith("/lb area 30 since 4320m")) {
				throw new AssertionError("Look up around me sent " + sent);
			}
			if (!context.computeOnClient(client -> services.get(QueryArea.class).active())) {
				throw new AssertionError("Look up around me didn't outline the area");
			}
			context.takeScreenshot("screen-lookup-recent");
			String plan = context.computeOnClient(client -> {
				Lookups lookups = services.get(Lookups.class);
				return lookups.plan(List.of("destroyed", "created")) + "|" + lookups.plan(List.of("created", "all")) + "|" + lookups.plan(List.of());
			});
			if (!plan.equals("[created, destroyed]|[all]|[all]")) {
				throw new AssertionError("Action plans came out as " + plan);
			}
			String picked = context.computeOnClient(client -> {
				MultiDropdown<?> picker = (MultiDropdown<?>) this.find(this.screen(kernel), button -> button instanceof MultiDropdown);
				if (picker == null) {
					return "no picker";
				}
				MultiDropdown<String> actions = this.strings(picker);
				actions.press();
				actions.toggle("created");
				actions.toggle("destroyed");
				return actions.chosen() + " " + actions.label().plain();
			});
			if (!picked.equals("[created, destroyed] " + KEY + "lookup.action.more")) {
				throw new AssertionError("Ticking two actions gave " + picked);
			}
			context.waitTicks(5);
			context.takeScreenshot("screen-lookup-actions");
			context.runOnClient(client -> this.screen(kernel).closeAllOverlays());
			this.press(context, "lookup.go");
			context.waitTicks(5);
			String queued = context.computeOnClient(client -> {
				List<Lookup> recent = services.get(Lookups.class).recent();
				return recent.size() < 2 ? "" : recent.get(1).command() + "|" + recent.get(0).command();
			});
			if (!queued.matches("/lb area 30 since 4320m created.*\\|/lb area 30 since 4320m destroyed.*")) {
				throw new AssertionError("Two ticked actions queued " + queued);
			}
			this.press(context, "lookup.go");
			context.waitTicks(2);
			context.takeScreenshot("screen-lookup-duplicate");

			context.runOnClient(client -> kernel.platform().client().screens().closeAll());
			this.run(context, kernel, "forensics hud");
			this.until(context, client -> kernel.platform().client().screens().current() instanceof HudEditScreen, "/forensics hud didn't open the HUD editor");
			context.waitTicks(5);
			context.takeScreenshot("screen-hud-edit");
			context.runOnClient(client -> kernel.platform().client().screens().closeAll());
			this.run(context, kernel, "forensics timeline start");
			context.waitTicks(10);
			context.takeScreenshot("timeline-start");
			this.run(context, kernel, "forensics timeline stop");

			this.open(context, kernel, "sources");
			this.press(context, "sources.edit");
			context.waitTicks(5);
			context.takeScreenshot("screen-sources-edit");
			String renamed = context.computeOnClient(client -> {
				Sources sources = services.get(Sources.class);
				LogSource bundled = sources.find("logblock");
				String server = services.get(Sessions.class).server();
				try {
					String json = sources.packJson(bundled, server);
					sources.saveOverride(bundled, server, json.replace("\"name\": \"LogBlock\"", "\"name\": \"LogBlock edited\""));
					String name = sources.active().displayName();
					sources.saveOverride(bundled, server, json.replaceAll("(?s)\"actions\": \\[.*?\\],\\s*", ""));
					int actions = sources.active().pack().queries().actions().size();
					sources.resetOverride(bundled, server);
					return name + "|" + actions + "|" + sources.active().displayName();
				} catch (IOException | PackException e) {
					return e.toString();
				}
			});
			if (!renamed.equals("LogBlock edited|4|LogBlock")) {
				throw new AssertionError("Saving and resetting a pack override gave " + renamed);
			}

			this.open(context, kernel, "players");
			this.press(context, "players.only");
			context.waitTicks(3);
			PlayerFilter filter = context.computeOnClient(client -> services.get(Sessions.class).active().filter());
			if (filter.accepted().size() != 1) {
				throw new AssertionError("Only didn't narrow the filter: " + filter.accepted());
			}
			context.takeScreenshot("screen-players-only");
			this.press(context, "players.show_all");
			context.waitTicks(3);
			if (!filter.accepted().isEmpty()) {
				throw new AssertionError("Show everyone left " + filter.accepted());
			}

			this.open(context, kernel, "edits");
			this.press(context, "edits.delete");
			context.waitTicks(3);
			if (this.size(context, services) != EDITS + 1) {
				throw new AssertionError("Delete didn't remove the selected edit");
			}
			this.press(context, "edits.hide");
			context.waitTicks(3);
			int visible = context.computeOnClient(client -> services.get(Sessions.class).active().visible().size());
			if (visible >= EDITS + 1) {
				throw new AssertionError("Hide didn't hide the selected edit's player");
			}
			context.takeScreenshot("screen-edits-hidden");
			context.runOnClient(client -> services.get(Undo.class).undo());
			context.getInput().resizeWindow(1600, 900);
			context.runOnClient(client -> {
				client.options.guiScale().set(2);
				//? if >=26.1 {
				client.resizeGui();
				//?} else
				//client.resizeDisplay();
			});
			this.open(context, kernel, "edits");
			context.takeScreenshot("screen-edits-wide");
			this.open(context, kernel, "lookup");
			context.takeScreenshot("screen-lookup-wide");
			context.runOnClient(client -> {
				client.options.guiScale().set(0);
				//? if >=26.1 {
				client.resizeGui();
				//?} else
				//client.resizeDisplay();
			});
			context.getInput().resizeWindow(854, 480);
			context.waitTicks(2);
			context.runOnClient(client -> kernel.platform().client().screens().closeAll());
			this.run(context, kernel, "forensics file delete screens");
		}
	}

	private void open(ClientGameTestContext context, Kernel kernel, String tab) {
		context.runOnClient(client -> kernel.platform().client().screens().closeAll());
		this.run(context, kernel, "forensics screen " + tab);
		this.until(context, client -> this.screen(kernel) != null && this.screen(kernel).selected().equals(tab), "/forensics screen " + tab + " didn't open that tab");
		context.waitTicks(5);
	}

	private ForensicsScreen screen(Kernel kernel) {
		UiScreen screen = kernel.platform().client().screens().current();
		return screen instanceof ForensicsScreen forensics ? forensics : null;
	}

	private void press(ClientGameTestContext context, String key) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		boolean pressed = context.computeOnClient(client -> {
			Button button = this.find(this.screen(kernel), KEY + key);
			if (button == null || !button.enabled()) {
				return false;
			}
			button.press();
			return true;
		});
		if (!pressed) {
			throw new AssertionError("No enabled button for " + key);
		}
	}

	private Button find(WidgetGroup group, String key) {
		return this.find(group, button -> button.label().plain().equals(key));
	}

	private Button find(WidgetGroup group, Predicate<Button> test) {
		if (group == null) {
			return null;
		}
		for (Widget child : group.children()) {
			if (child instanceof Button button && test.test(button)) {
				return button;
			}
			if (child instanceof WidgetGroup inner) {
				Button found = this.find(inner, test);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	@SuppressWarnings("unchecked")
	private MultiDropdown<String> strings(MultiDropdown<?> picker) {
		return (MultiDropdown<String>) picker;
	}

	private List<String> reply(String args) {
		List<String> lines = new ArrayList<>();
		if (args.equals("coords limit 1")) {
			lines.add("Block changes:");
			lines.add("(1) " + TIME.format(Instant.now()) + " Probe destroyed stone at 0:-60:0");
		} else if (args.equals("player " + PLAYER + " coords")) {
			lines.add("Block changes:");
			lines.add(this.line(1, PLAYER, 0, "destroyed diamond_ore", 10, 10));
			lines.add(this.line(2, PLAYER, 20, "destroyed diamond_ore", 11, 10));
			lines.add(this.line(3, PLAYER, 50, "destroyed stone", 12, 10));
			lines.add(this.line(4, PLAYER, 60, "created torch", 14, 10));
			lines.add(this.line(5, PLAYER, 180, "destroyed iron_ore", 20, 10));
			lines.add(this.line(6, PLAYER, 200, "destroyed iron_ore", 21, 11));
			lines.add(this.line(7, PLAYER, 360, "destroyed deepslate_diamond_ore", 30, 10));
		} else if (args.equals("player Helper coords")) {
			lines.add("Block changes:");
			lines.add(this.line(1, "Helper", 400, "created oak_planks", 5, 6));
			lines.add(this.line(2, "Helper", 420, "replaced grass_block with dirt", 6, 6));
		} else {
			lines.add("No results found.");
		}
		return lines;
	}

	private String line(int number, String player, int seconds, String change, int x, int z) {
		return "(" + number + ") " + TIME.format(this.start.plusSeconds(seconds)) + " " + player + " " + change + " at " + x + ":-60:" + z;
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
		throw new AssertionError(failure);
	}

	private void forget(Path path) {
		try {
			Files.deleteIfExists(path);
		} catch (IOException e) {
			throw new AssertionError("Couldn't delete " + path, e);
		}
	}
}
