package com.nick22985.lib.gametest;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.ItemList;
import com.nick22985.forensics.api.PlayerFilter;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.ServerProfiles;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.Sources;
import com.nick22985.forensics.api.TimePrecision;
import com.nick22985.forensics.api.query.QueryDriver;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.forensics.screens.EditRow;
import com.nick22985.forensics.screens.EditTable;
import com.nick22985.forensics.screens.util.ScreenUtil;
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.item.FabricGameItem;
import com.nick22985.lib.fabric.mixin.AbstractContainerScreenAccessor;
import com.nick22985.lib.fabric.ui.McSlotHighlights;
import com.nick22985.lib.fabric.ui.SlotHighlightHost;
import com.nick22985.lib.fabric.util.McClientUtil;
import com.nick22985.lib.fabric.util.McTextUtil;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.module.Services;
import com.nick22985.lib.platform.BlockPos;
import com.nick22985.lib.text.ClickAction;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.TextSpan;
import com.nick22985.lib.ui.Modifiers;
import com.nick22985.lib.ui.MouseButton;
import com.nick22985.lib.ui.MouseInput;
import com.nick22985.lib.ui.UiScreen;
import com.nick22985.lib.ui.container.SlotHighlight;
import com.nick22985.lib.ui.Widget;
import com.nick22985.lib.ui.WidgetGroup;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.MultiDropdown;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public class CoreProtectGameTest implements FabricClientGameTest {
	private static final String PLAYER = "Griefer";
	private static final int EDITS = 9;
	private static final int TIMEOUT = 400;
	//? if >=1.21.5 {
	private static final String BOOTS_42 = "netherite_boots[custom_name={text:\"MYTHICAL FISHING BOOTS\",color:\"aqua\",italic:true},lore=[\"Lure III\",\"ID: #42\"]]";
	private static final String BOOTS_77 = "netherite_boots[custom_name={text:\"MYTHICAL FISHING BOOTS\",color:\"aqua\",italic:true},lore=[\"ID: #77\"]]";
	//?} else {
	/*private static final String BOOTS_42 = "netherite_boots[custom_name='{\"text\":\"MYTHICAL FISHING BOOTS\",\"color\":\"aqua\",\"italic\":true}',lore=['\"Lure III\"','\"ID: #42\"']]";
	private static final String BOOTS_77 = "netherite_boots[custom_name='{\"text\":\"MYTHICAL FISHING BOOTS\",\"color\":\"aqua\",\"italic\":true}',lore=['\"ID: #77\"']]";
	*///?}

	@Override
	public void runTest(ClientGameTestContext context) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		Services services = kernel.services();
		this.forget(services.get(ServerProfiles.class).path(Sessions.SINGLEPLAYER));
		FakeLogServer co = new FakeLogServer("co", this::reply);
		context.runOnClient(client -> {
			services.get(Sessions.class).clear(Sessions.SINGLEPLAYER);
			services.get(ItemList.class).clear();
		});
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
			this.until(context, client -> !services.get(QueryDriver.class).busy(), "The first lookup never finished");
			co.clear();
			this.run(context, kernel, "co l u:" + PLAYER);
			this.until(context, client -> co.received().contains("l 2") && !services.get(QueryDriver.class).busy(), "The repeated lookup never fetched page 2");
			context.waitTicks(10);
			if (this.size(services) != EDITS) {
				throw new AssertionError("Running the lookup again left " + this.size(services) + " edits instead of " + EDITS);
			}
			List<String> picks = context.computeOnClient(this::picks);
			if (picks.isEmpty()) {
				throw new AssertionError("The repeated lookup's lines have no pick command");
			}
			context.runOnClient(client -> services.get(Selection.class).clear());
			this.run(context, kernel, picks.get(0).substring(1));
			if (context.computeOnClient(client -> services.get(Selection.class).edit()) == null) {
				throw new AssertionError("Clicking a line from the repeated lookup didn't select its edit: " + picks.get(0));
			}
			context.takeScreenshot("coreprotect-chat");
			boolean items = context.computeOnClient(client -> services.get(Sessions.class).active().store().edits().stream()
				.anyMatch(edit -> edit.action() == Action.DROPPED && edit.extra().equals("x5") && edit.block().path().equals("stone_axe")));
			if (!items) {
				throw new AssertionError("A CoreProtect item row didn't become a dropped edit");
			}
			Edit boots = context.computeOnClient(client -> services.get(Sessions.class).active().store().at(new BlockPos(24, -60, 10)).stream().findFirst().orElse(null));
			if (boots == null || boots.item() == null || !"MYTHICAL FISHING BOOTS".equals(boots.itemName()) || !boots.item().lines().contains("ID: #42")) {
				throw new AssertionError("The item hover wasn't read: " + boots);
			}
			if (!this.chatContains(context, "MYTHICAL FISHING BOOTS x1")) {
				throw new AssertionError("The rewritten chat line didn't use the custom item name: " + context.computeOnClient(this::chat));
			}
			this.run(context, kernel, "co inspect-again");
			if (this.size(services) != EDITS) {
				throw new AssertionError("Inspecting a block the lookup already logged left " + this.size(services) + " edits instead of " + EDITS);
			}
			this.run(context, kernel, "forensics items only mythical");
			int filtered = context.computeOnClient(client -> (int) services.get(Sessions.class).active().store().edits().stream().filter(services.get(Sessions.class).active().filter()::test).count());
			this.run(context, kernel, "forensics items clear");
			if (filtered != 1) {
				throw new AssertionError("/forensics items only mythical kept " + filtered + " edits instead of 1");
			}
			this.run(context, kernel, "forensics screen edits");
			context.waitTicks(10);
			context.takeScreenshot("coreprotect-items");
			boolean opened = context.computeOnClient(client -> {
				Button subject = this.button(kernel.platform().client().screens().current(), widget -> widget.label().plain().equals("forensics.forensics-screens.edits.subject.any"));
				if (subject == null) {
					return false;
				}
				subject.press();
				return true;
			});
			if (!opened) {
				throw new AssertionError("The Edits tab has no block and item picker");
			}
			context.waitTicks(5);
			context.takeScreenshot("coreprotect-pick");
			String kinds = context.computeOnClient(client -> {
				UiScreen screen = kernel.platform().client().screens().current();
				screen.closeAllOverlays();
				Session session = services.get(Sessions.class).active();
				if (!ScreenUtil.subjects(session.store().edits(), Set.of()).stream().anyMatch(subject -> "MYTHICAL FISHING BOOTS".equals(subject.item()))) {
					return "the picker has no MYTHICAL FISHING BOOTS";
				}
				@SuppressWarnings("unchecked")
				MultiDropdown<Action> actions = (MultiDropdown<Action>) this.button(screen, widget -> widget instanceof MultiDropdown);
				actions.press();
				actions.toggle(Action.REMOVED);
				long removed = session.store().edits().stream().filter(edit -> edit.action() == Action.REMOVED).count();
				return session.visible().size() == removed && removed > 0 ? "" : session.visible().size() + " shown for " + removed + " taken";
			});
			if (!kinds.isEmpty()) {
				throw new AssertionError("Filtering the Edits tab by kind failed: " + kinds);
			}
			context.waitTicks(5);
			context.takeScreenshot("coreprotect-kinds");
			context.runOnClient(client -> services.get(Sessions.class).active().filter().actions(List.of()));
			context.runOnClient(client -> services.get(Selection.class).select(services.get(Sessions.class).active(), boots));
			context.waitTicks(5);
			co.clear();
			boolean traced = context.computeOnClient(client -> {
				kernel.platform().client().screens().current().closeAllOverlays();
				Button trace = this.button(kernel.platform().client().screens().current(), widget -> widget.label().plain().equals("forensics.forensics-screens.edits.trace"));
				if (trace == null || !trace.enabled()) {
					return false;
				}
				trace.press();
				return true;
			});
			if (!traced) {
				throw new AssertionError("The Edits panel has no Trace button for an item edit");
			}
			this.until(context, client -> co.received().stream().anyMatch(args -> args.contains("a:item i:netherite_boots")) && !services.get(QueryDriver.class).busy(), "Trace never asked for drops and pickups: " + co.received());
			if (co.received().stream().noneMatch(args -> args.startsWith("l t:") && args.endsWith("a:container i:netherite_boots"))) {
				throw new AssertionError("Trace never asked for container changes: " + co.received());
			}
			context.waitTicks(10);
			context.takeScreenshot("coreprotect-trace");
			String trail = context.computeOnClient(client -> {
				List<Edit> visible = services.get(Sessions.class).active().visible();
				List<String> steps = new ArrayList<>();
				for (Edit edit : visible) {
					steps.add(edit.player() + " " + edit.action() + " " + edit.pos().x());
				}
				return String.join(", ", steps);
			});
			if (!trail.equals(PLAYER + " ADDED 24, Alex REMOVED 24, Alex ADDED 40")) {
				throw new AssertionError("Trace showed " + trail);
			}
			double[] row = context.computeOnClient(client -> {
				Widget table = this.widget(kernel.platform().client().screens().current(), widget -> widget instanceof EditTable);
				double scale = client.getWindow().getGuiScale();
				return new double[] {(table.x() + 60) * scale, (table.y() + 8) * scale};
			});
			context.getInput().setCursorPos(row[0], row[1]);
			context.waitTicks(5);
			context.takeScreenshot("coreprotect-hover");
			boolean keyed = context.computeOnClient(client -> {
				Button key = this.button(kernel.platform().client().screens().current(), widget -> widget.label().plain().equals("forensics.forensics-screens.edits.key"));
				if (key == null) {
					return false;
				}
				key.press();
				return true;
			});
			if (!keyed) {
				throw new AssertionError("The Edits tab has no key button");
			}
			context.waitTicks(5);
			context.takeScreenshot("coreprotect-key");
			context.runOnClient(client -> kernel.platform().client().screens().current().closeAllOverlays());
			context.runOnClient(client -> {
				PlayerFilter filter = services.get(Sessions.class).active().filter();
				filter.actions(List.of());
				filter.block(null);
				filter.item(null);
				filter.clearWindow();
				services.get(Selection.class).select(services.get(Sessions.class).active(), boots);
			});
			context.waitTicks(5);
			String ranged = context.computeOnClient(client -> {
				EditTable table = (EditTable) this.widget(kernel.platform().client().screens().current(), widget -> widget instanceof EditTable);
				int start = -1;
				for (int i = 0; i < table.rows().size(); i++) {
					if (table.rows().get(i).edit().equals(boots)) {
						start = i;
					}
				}
				int end = start + 2 < table.rows().size() ? start + 2 : start - 2;
				if (start < 0 || end < 0) {
					return "no room for a run of three rows around the boots in " + table.rows().size() + " rows";
				}
				table.reveal(table.rows().get(end).edit());
				table.mouseClicked(new MouseInput(table.contentX() + 60, table.contentY() + end * EditTable.ROW_HEIGHT - table.scroll() + 5, MouseButton.LEFT, new Modifiers(true, false, false, false), false));
				if (table.marked().size() != 3) {
					return "shift-clicking two rows past the boots marked " + table.marked().size() + " rows instead of 3";
				}
				table.reveal(boots);
				table.mouseClicked(new MouseInput(table.contentX() + 60, table.contentY() + start * EditTable.ROW_HEIGHT - table.scroll() + 5, MouseButton.LEFT, Modifiers.NONE, false));
				return table.marked().isEmpty() ? "" : "a plain click left " + table.marked().size() + " rows marked";
			});
			if (!ranged.isEmpty()) {
				throw new AssertionError(ranged);
			}
			context.waitTicks(5);
			String marked = context.computeOnClient(client -> {
				EditTable table = (EditTable) this.widget(kernel.platform().client().screens().current(), widget -> widget instanceof EditTable);
				for (int i = 0; i < table.rows().size(); i++) {
					Edit edit = table.rows().get(i).edit();
					if (edit.action() == Action.DROPPED && edit.block().path().equals("stone_axe")) {
						table.reveal(edit);
						table.mouseClicked(new MouseInput(table.contentX() + 60, table.contentY() + i * EditTable.ROW_HEIGHT - table.scroll() + 5, MouseButton.LEFT, new Modifiers(false, true, false, false), false));
						return "";
					}
				}
				List<String> seen = new ArrayList<>();
				for (EditRow shown : table.rows()) {
					seen.add(shown.edit().action() + " " + shown.edit().block().id());
				}
				return "no dropped stone axe row in " + seen;
			});
			if (!marked.isEmpty()) {
				throw new AssertionError(marked);
			}
			context.waitTicks(5);
			co.clear();
			boolean tracedMany = context.computeOnClient(client -> {
				Button trace = this.button(kernel.platform().client().screens().current(), widget -> widget.label().plain().equals("forensics.forensics-screens.edits.trace.many"));
				if (trace == null || !trace.enabled()) {
					return false;
				}
				trace.press();
				return true;
			});
			if (!tracedMany) {
				throw new AssertionError("Ctrl-clicking a second item row didn't turn Trace into Trace 2");
			}
			this.until(context, client -> co.received().stream().anyMatch(args -> args.startsWith("l t:") && args.endsWith("a:item i:netherite_boots,stone_axe")) && !services.get(QueryDriver.class).busy(), "Tracing two items never asked for both at once: " + co.received());
			if (co.received().stream().noneMatch(args -> args.startsWith("l t:") && args.endsWith("a:container i:netherite_boots,stone_axe"))) {
				throw new AssertionError("Tracing two items never asked for container changes of both: " + co.received());
			}
			context.getInput().setCursorPos(0, 0);
			context.waitTicks(10);
			context.takeScreenshot("coreprotect-trace-many");
			String trailMany = context.computeOnClient(client -> {
				List<String> steps = new ArrayList<>();
				for (Edit edit : services.get(Sessions.class).active().visible()) {
					steps.add(edit.player() + " " + edit.action() + " " + edit.pos().x());
				}
				return String.join(", ", steps);
			});
			if (!trailMany.equals(PLAYER + " DROPPED 23, " + PLAYER + " ADDED 24, Alex REMOVED 24, Alex ADDED 40, Alex PICKED_UP 23")) {
				throw new AssertionError("Tracing two items showed " + trailMany);
			}
			boolean listed = context.computeOnClient(client -> {
				Button list = this.button(kernel.platform().client().screens().current(), widget -> widget.label().plain().equals("forensics.forensics-screens.edits.list.count"));
				if (list == null || !list.selected()) {
					return false;
				}
				list.press();
				return true;
			});
			if (!listed) {
				throw new AssertionError("Tracing two items didn't turn on the List button");
			}
			context.waitTicks(120);
			context.takeScreenshot("coreprotect-list");
			context.runOnClient(client -> kernel.platform().client().screens().current().closeAllOverlays());
			context.runOnClient(client -> kernel.platform().client().screens().closeAll());
			int[] chest = world.getServer().computeOnServer(server -> {
				net.minecraft.core.BlockPos at = server.getPlayerList().getPlayers().get(0).blockPosition().above(3);
				return new int[] {at.getX(), at.getY(), at.getZ()};
			});
			String where = chest[0] + " " + chest[1] + " " + chest[2];
			world.getServer().runCommand("setblock " + where + " chest");
			world.getServer().runCommand("item replace block " + where + " container.0 with " + BOOTS_42);
			world.getServer().runCommand("item replace block " + where + " container.1 with " + BOOTS_77);
			world.getServer().runCommand("item replace block " + where + " container.2 with stone_axe");
			world.getServer().runCommand("item replace block " + where + " container.3 with diamond 64");
			world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().get(0).openMenu((MenuProvider) server.overworld().getBlockEntity(new net.minecraft.core.BlockPos(chest[0], chest[1], chest[2]))));
			context.waitTicks(10);
			String lit = context.computeOnClient(client -> {
				if (!(McClientUtil.screen() instanceof AbstractContainerScreen<?> screen)) {
					return "no chest screen: " + McClientUtil.screen();
				}
				List<SlotHighlight> highlights = kernel.registries().get(SlotHighlight.REGISTRY).values();
				List<String> colours = new ArrayList<>();
				for (int i = 0; i < 4; i++) {
					FabricGameItem item = FabricGameItem.of(screen.getMenu().slots.get(i).getItem());
					int colour = 0;
					for (SlotHighlight highlight : highlights) {
						colour = colour == 0 ? highlight.colour().applyAsInt(item) : colour;
					}
					colours.add(colour == 0 ? "-" : "lit");
				}
				return String.join(" ", colours);
			});
			if (!lit.equals("lit - lit -")) {
				throw new AssertionError("The chest lit up " + lit + " instead of the traced boots and axe");
			}
			double[] slot = context.computeOnClient(client -> {
				AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) McClientUtil.screen();
				Slot first = screen.getMenu().slots.get(0);
				double scale = client.getWindow().getGuiScale();
				return new double[] {(((AbstractContainerScreenAccessor) screen).nick22985lib$leftPos() + first.x + 8) * scale, (((AbstractContainerScreenAccessor) screen).nick22985lib$topPos() + first.y + 8) * scale};
			});
			context.getInput().setCursorPos(slot[0], slot[1]);
			context.waitTicks(5);
			context.takeScreenshot("coreprotect-chest");
			context.runOnClient(client -> client.player.closeContainer());
			context.waitTicks(5);
			world.getServer().runCommand("setblock " + where + " air");
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("item replace entity @a hotbar.0 with " + BOOTS_42);
			world.getServer().runCommand("item replace entity @a hotbar.1 with " + BOOTS_77);
			context.waitTicks(20);
			context.runOnClient(client -> McClientUtil.setScreen(new InventoryScreen(client.player)));
			context.waitTicks(5);
			this.checkInventory(context, "InventoryScreen");
			context.getInput().setCursorPos(0, 0);
			context.takeScreenshot("coreprotect-inventory");
			context.runOnClient(client -> McClientUtil.setScreen(null));
			world.getServer().runCommand("gamemode creative @a");
			context.waitTicks(20);
			context.runOnClient(client -> McClientUtil.setScreen(new CreativeModeInventoryScreen(client.player, client.player.level().enabledFeatures(), false)));
			context.waitTicks(5);
			this.checkInventory(context, "CreativeModeInventoryScreen");
			context.takeScreenshot("coreprotect-creative");
			context.runOnClient(client -> McClientUtil.setScreen(null));
			world.getServer().runCommand("item replace entity @a hotbar.1 with air");
			world.getServer().runCommand("item replace entity @a hotbar.0 with air");
			context.waitTicks(5);
			context.runOnClient(client -> {
				PlayerFilter filter = services.get(Sessions.class).active().filter();
				filter.actions(List.of());
				filter.block(null);
				filter.item(null);
				filter.clearWindow();
			});
			this.run(context, kernel, "forensics edits remove Alex");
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
			this.run(context, kernel, "forensics legend");
			if (!this.chatContains(context, "picked up an item") || !this.chatContains(context, "about 6 hours ago")) {
				throw new AssertionError("/forensics legend didn't list the symbols: " + context.computeOnClient(this::chat));
			}
			context.takeScreenshot("coreprotect-legend");
			this.run(context, kernel, "forensics servertime");
			if (!this.chatContains(context, "CoreProtect doesn't support")) {
				throw new AssertionError("/forensics servertime should say CoreProtect can't probe");
			}
			if (this.chatContains(context, "Unknown") || this.chatContains(context, "forensics.forensics")) {
				throw new AssertionError("A command failed or a message wasn't translated: " + context.computeOnClient(this::chat));
			}
			this.run(context, kernel, "co inspect-test");
			int inspected = context.computeOnClient(client -> services.get(Sessions.class).active().store().at(new BlockPos(30, -60, 10)).size());
			if (inspected != 2) {
				throw new AssertionError("Inspector lines gave " + inspected + " edits at the inspected block instead of 2; chat was " + context.computeOnClient(this::chat));
			}
			this.run(context, kernel, "co lone-test");
			if (!this.chatContains(context, PLAYER + " placed dirt")) {
				throw new AssertionError("A log line with nothing after it never showed in chat: " + context.computeOnClient(this::chat));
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
			lines.add("0.04/h ago - " + PLAYER + " added x1 <COMPONENT>POPUP|§b§oMYTHICAL FISHING BOOTS§7\n§7Lure III\n§7ID: §f#42|netherite_boots</COMPONENT>.");
			lines.add("^ (x24/y-60/z10/world) (a:container)");
			lines.add("Page 2/2. View older data by typing \"/co l <page>\".");
		} else if (args.startsWith("l t:") && args.endsWith("a:item i:netherite_boots,stone_axe")) {
			lines.add("----- CoreProtect Lookup Results -----");
			lines.add("0.01/h ago + Alex picked up x5 stone_axe.");
			lines.add("^ (x23/y-60/z10/world) (a:item)");
		} else if (args.startsWith("l t:") && args.contains("a:container i:netherite_boots")) {
			lines.add("----- CoreProtect Lookup Results -----");
			lines.add("0.03/h ago - Alex removed x1 <COMPONENT>POPUP|§b§oMYTHICAL FISHING BOOTS§7\n§7Lure III\n§7ID: §f#42|netherite_boots</COMPONENT>.");
			lines.add("^ (x24/y-60/z10/world) (a:container)");
			lines.add("0.02/h ago - Alex added x1 <COMPONENT>POPUP|§b§oMYTHICAL FISHING BOOTS§7\n§7Lure III\n§7ID: §f#42|netherite_boots</COMPONENT>.");
			lines.add("^ (x40/y-60/z10/world) (a:container)");
			lines.add("0.02/h ago - Alex added x1 <COMPONENT>POPUP|§b§oMYTHICAL FISHING BOOTS§7\n§7ID: §f#77|netherite_boots</COMPONENT>.");
			lines.add("^ (x41/y-60/z10/world) (a:container)");
		} else if (args.equals("inspect-test")) {
			lines.add("----- CoreProtect ----- (x30/y-60/z10)");
			lines.add("0.02/h ago - " + PLAYER + " placed stone.");
			lines.add("0.01/h ago - " + PLAYER + " broke stone.");
		} else if (args.equals("inspect-again")) {
			lines.add("----- CoreProtect ----- (x22/y-60/z10)");
			lines.add("0.08/h ago - " + PLAYER + " removed x64 diamond.");
		} else if (args.equals("lone-test")) {
			lines.add("----- CoreProtect Lookup Results -----");
			lines.add("0.03/h ago - " + PLAYER + " placed dirt.");
		} else {
			lines.add("CoreProtect - No results found.");
		}
		return lines;
	}

	private Widget widget(WidgetGroup group, Predicate<Widget> test) {
		for (Widget child : group.children()) {
			if (test.test(child)) {
				return child;
			}
			if (child instanceof WidgetGroup inner) {
				Widget found = this.widget(inner, test);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	private Button button(WidgetGroup group, Predicate<Button> test) {
		if (group == null) {
			return null;
		}
		for (Widget child : group.children()) {
			if (child instanceof Button button && test.test(button)) {
				return button;
			}
			if (child instanceof WidgetGroup inner) {
				Button found = this.button(inner, test);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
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
		List<String> lines = new ArrayList<>();
		for (Component message : this.messages(client)) {
			lines.add(message.getString());
		}
		return lines;
	}

	private List<String> picks(Minecraft client) {
		List<String> commands = new ArrayList<>();
		for (Component message : this.messages(client)) {
			for (TextSpan span : McTextUtil.fromMc(message).flatten()) {
				ClickEvent click = span.style().clickEvent();
				if (click != null && click.action() == ClickAction.RUN_COMMAND && click.value().startsWith("/forensics pick ") && !click.value().endsWith(" tp")) {
					commands.add(click.value());
					break;
				}
			}
		}
		return commands;
	}

	private List<Component> messages(Minecraft client) {
		//? if >=26.2 {
		ChatComponent chat = client.gui.hud.getChat();
		//?} else
		//ChatComponent chat = client.gui.getChat();
		List<Component> messages = new ArrayList<>();
		try {
			Field field = ChatComponent.class.getDeclaredField("allMessages");
			field.setAccessible(true);
			for (Object message : (List<?>) field.get(chat)) {
				Method content = message.getClass().getMethod("content");
				messages.add((Component) content.invoke(message));
			}
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("Couldn't read the chat", e);
		}
		return messages;
	}

	private void forget(Path path) {
		try {
			Files.deleteIfExists(path);
		} catch (IOException e) {
			throw new AssertionError("Couldn't delete " + path, e);
		}
	}

	private void checkInventory(ClientGameTestContext context, String name) {
		String problem = context.computeOnClient(client -> {
			if (!(McClientUtil.screen() instanceof AbstractContainerScreen<?> screen) || !screen.getClass().getSimpleName().equals(name)) {
				return name + " isn't open, " + McClientUtil.screen() + " is";
			}
			//? if >=1.21.8 {
			McSlotHighlights highlights = ((SlotHighlightHost) screen).nick22985lib$slotHighlights();
			//?} else
			//McSlotHighlights highlights = new McSlotHighlights(screen, LibRuntime.INSTANCE.kernel().registries().get(SlotHighlight.REGISTRY).values());
			if (highlights == null) {
				return "No slot highlights on " + name;
			}
			ItemStack listed = client.player.getInventory().getItem(0);
			ItemStack other = client.player.getInventory().getItem(1);
			if (listed.isEmpty() || other.isEmpty()) {
				return "The hotbar boots never arrived";
			}
			if (highlights.colour(listed) == 0) {
				return "The listed boots aren't highlighted on " + name;
			}
			return highlights.colour(other) == 0 ? null : "Boots #77 are highlighted on " + name;
		});
		if (problem != null) {
			throw new AssertionError(problem);
		}
	}
}
