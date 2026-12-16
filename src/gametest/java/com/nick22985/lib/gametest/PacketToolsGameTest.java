package com.nick22985.lib.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.mixin.AbstractContainerScreenAccessor;
import com.nick22985.lib.fabric.net.RawPayload;
import com.nick22985.lib.fabric.ui.HostScreen;
import com.nick22985.lib.fabric.util.McIdUtil;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.platform.ChannelMessage;
import com.nick22985.lib.platform.ConnectionEvent;
import com.nick22985.lib.platform.ConnectionStep;
import com.nick22985.lib.platform.PacketMessage;
import com.nick22985.lib.ui.UiScreen;
import com.nick22985.lib.ui.Widget;
import com.nick22985.lib.ui.WidgetGroup;
import com.nick22985.lib.ui.tool.ToolStrip;
import com.nick22985.lib.ui.tool.ToolTab;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.LineList;
import com.nick22985.lib.ui.widget.Segmented;
import com.nick22985.lib.util.PacketFieldUtil;
import com.nick22985.packettools.packets.PacketsScreen;
import com.nick22985.packettools.packets.rate.LagKind;
import com.nick22985.packettools.packets.rate.RateView;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.login.ServerboundHelloPacket;
import net.minecraft.server.level.ServerPlayer;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public class PacketToolsGameTest implements FabricClientGameTest {
	private static final String CHANNEL = "worldedit:cui";
	private static final int TITLE_OFFSET = 4;
	private static final int TOOL_TAB_EXTRA = 14;
	private static final long FREEZE_MS = 700L;

	@Override
	public void runTest(ClientGameTestContext context) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		List<ChannelMessage> channels = new CopyOnWriteArrayList<>();
		List<PacketMessage> packets = new CopyOnWriteArrayList<>();
		List<ConnectionEvent> connections = new CopyOnWriteArrayList<>();
		context.runOnClient(client -> {
			kernel.platform().client().channels().watch(channels::add);
			kernel.platform().client().packets().watch(name -> true, packets::add);
			kernel.platform().client().packets().watchConnections(connections::add);
		});
		Path connectionLog = context.computeOnClient(client -> kernel.platform().game().gameDir().resolve("packettools/logs/connections.log"));
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
			context.waitTicks(20);
			this.expectConnection(connections, ConnectionStep.OPENED, ConnectionStep.CONNECTED, ConnectionStep.LOGIN, ConnectionStep.LOGGED_IN);
			context.runOnClient(client -> {
				Connection second = new Connection(PacketFlow.CLIENTBOUND);
				LibRuntime.INSTANCE.connections().sent(second, new ServerboundHelloPacket("Second", UUID.randomUUID()));
				LibRuntime.INSTANCE.connections().closed(second);
			});
			context.waitTicks(5);
			String logged = this.read(connectionLog);
			if (!logged.contains("!! ") || !logged.contains("started a login")) {
				throw new AssertionError("A second login while the world was open wasn't flagged in " + connectionLog + ":\n" + logged);
			}
			this.expectScreen(context, kernel, "connections", "ConnectionsScreen");
			context.takeScreenshot("packettools-connections");
			this.clickWidget(context, LineList.class, 0.3, -6);
			context.takeScreenshot("packettools-connections-detail");
			this.close(context);
			byte[] sent = "s|cuboid".getBytes(StandardCharsets.UTF_8);
			RawPayload payload = new RawPayload(new CustomPacketPayload.Type<>(McIdUtil.parse(CHANNEL)), sent);
			world.getServer().runOnServer(server -> {
				for (ServerPlayer player : server.getPlayerList().getPlayers()) {
					ServerPlayNetworking.send(player, payload);
				}
			});
			context.waitTicks(5);
			this.expectChannel(channels, true, sent, "the server's CUI message");

			byte[] handshake = "v|4".getBytes(StandardCharsets.UTF_8);
			world.getServer().runOnServer(server -> ServerPlayNetworking.registerGlobalReceiver(payload.type(), (received, handler) -> {
			}));
			context.runOnClient(client -> kernel.platform().client().channels().send(CHANNEL, handshake));
			context.waitTicks(5);
			this.expectChannel(channels, false, handshake, "the client's CUI handshake");

			channels.clear();
			RawPayload bundled = new RawPayload(new CustomPacketPayload.Type<>(McIdUtil.parse(CHANNEL)), sent);
			world.getServer().runOnServer(server -> {
				for (ServerPlayer player : server.getPlayerList().getPlayers()) {
					player.connection.send(new ClientboundBundlePacket(List.of(new ClientboundCustomPayloadPacket(bundled), new ClientboundSetActionBarTextPacket(Component.literal("bundled")))));
				}
			});
			context.waitTicks(5);
			this.expectChannel(channels, true, sent, "a CUI message inside a bundle");
			this.expectBundle(packets, "minecraft:custom_payload", "minecraft:set_action_bar_text");

			context.runOnClient(client -> kernel.platform().client().commands().send("gamemode survival"));
			context.waitTicks(10);
			this.expectPacket(packets, false, "minecraft:chat_command", "gamemode survival");
			this.expectPacket(packets, true, "minecraft:game_event", "");
			this.expectPacket(packets, true, "minecraft:custom_payload", CHANNEL);

			this.expectScreen(context, kernel, "channels", "ChannelsScreen");
			context.takeScreenshot("packettools-channels");
			this.close(context);
			this.expectScreen(context, kernel, "packets", "PacketsScreen");
			context.takeScreenshot("packettools-packets");
			this.clickWidget(context, LineList.class, 0.3, -6);
			context.takeScreenshot("packettools-packets-detail");
			this.clickWidget(context, Segmented.class, 0.75, 8);
			context.takeScreenshot("packettools-packets-types");
			this.clickTool(context, kernel, "channels");
			this.expectShown(context, "ChannelsScreen", "the Channels tool tab");
			context.takeScreenshot("packettools-tools-channels");
			this.clickTool(context, kernel, "connections");
			this.expectShown(context, "ConnectionsScreen", "the Connections tool tab");
			this.clickTool(context, kernel, "packets");
			this.expectShown(context, "PacketsScreen", "the Packets tool tab");
			this.close(context);

			context.runOnClient(client -> this.freeze());
			context.waitTicks(60);
			this.expectScreen(context, kernel, "packets rate", "PacketsScreen");
			context.waitTicks(10);
			boolean froze = context.computeOnClient(client -> this.packets(client).rate().events().stream().anyMatch(event -> event.kind() == LagKind.FREEZE));
			if (!froze) {
				throw new AssertionError("The Rate tab didn't flag a " + FREEZE_MS + " ms client freeze");
			}
			context.takeScreenshot("packettools-packets-rate");
			this.clickIn(context, RateView.class, LineList.class, 0.3, 6);
			context.takeScreenshot("packettools-packets-rate-event");
			String report = context.computeOnClient(client -> this.packets(client).agentReport());
			if (!report.contains("### Client freeze") || !report.contains("(asked about)") || !report.contains("## What the numbers mean")) {
				throw new AssertionError("The AI report didn't describe the selected freeze:\n" + report);
			}
			Path reportFile = context.computeOnClient(client -> kernel.platform().game().gameDir().resolve("packettools/gametest-agent.md"));
			this.write(reportFile, report);
			boolean jumped = context.computeOnClient(client -> {
				List<Button> buttons = ((HostScreen) this.screen(client)).ui().children().stream().filter(Button.class::isInstance).map(Button.class::cast).toList();
				Button show = buttons.get(buttons.size() - 1);
				if (!show.enabled()) {
					throw new AssertionError("Show in log stayed disabled with a lag event selected");
				}
				show.press();
				return this.packets(client).tab() == 0;
			});
			if (!jumped) {
				throw new AssertionError("Show in log didn't switch to the Log tab");
			}
			context.waitTicks(5);
			context.takeScreenshot("packettools-packets-rate-log");
			this.close(context);

			context.runOnClient(client -> kernel.platform().client().commands().send("packets save gametest-log"));
			context.waitTicks(10);
			Path saved = context.computeOnClient(client -> kernel.platform().game().gameDir().resolve("packettools/logs/gametest-log.json"));
			if (!Files.isRegularFile(saved)) {
				throw new AssertionError("/packets save wrote nothing to " + saved);
			}
			this.expectScreen(context, kernel, "packets open gametest-log", "PacketsScreen");
			int opened = context.computeOnClient(client -> this.viewed(client, true));
			if (opened < 10) {
				throw new AssertionError("/packets open showed " + opened + " packets");
			}
			context.takeScreenshot("packettools-packets-saved");
			this.clickWidget(context, LineList.class, 0.3, -6);
			context.takeScreenshot("packettools-packets-saved-detail");
			context.runOnClient(client -> this.packets(client).live());
			context.waitTicks(2);
			context.computeOnClient(client -> this.viewed(client, false));
			context.runOnClient(client -> this.packets(client).filesDropped(List.of(saved)));
			context.waitTicks(2);
			int dropped = context.computeOnClient(client -> this.viewed(client, true));
			if (dropped != opened) {
				throw new AssertionError("Dropping the saved log showed " + dropped + " packets, not " + opened);
			}
			this.close(context);

			context.runOnClient(client -> kernel.platform().client().commands().send("give @s minecraft:diamond_sword"));
			context.waitTicks(10);
			this.expectScreen(context, kernel, "packets", "PacketsScreen");
			this.clickTool(context, kernel, "editor");
			context.waitTicks(10);
			this.expectShown(context, "EditorScreen", "the NBT Editor tool tab");
			context.takeScreenshot("packettools-tools-editor");
			this.clickTool(context, kernel, "heads");
			this.expectShown(context, "HeadDbScreen", "the Heads tool tab");
			context.takeScreenshot("packettools-tools-heads");
			this.clickTool(context, kernel, "models");
			this.expectShown(context, "PackModelsScreen", "the Models tool tab");
			context.takeScreenshot("packettools-tools-models");
			this.clickTool(context, kernel, "channels");
			this.expectShown(context, "ChannelsScreen", "the Channels tool tab from models");
			this.close(context);
			this.expectScreen(context, kernel, "tools", "ChannelsScreen");
			this.close(context);
			this.expectScreen(context, kernel, "tools forensics", "ForensicsScreen");
			this.close(context);

			context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
			context.waitTicks(5);
			double[] title = context.computeOnClient(client -> {
				AbstractContainerScreenAccessor screen = (AbstractContainerScreenAccessor) this.screen(client);
				double scale = client.getWindow().getGuiScale();
				return new double[] {(screen.nick22985lib$leftPos() + screen.nick22985lib$titleLabelX() + TITLE_OFFSET) * scale, (screen.nick22985lib$topPos() + screen.nick22985lib$titleLabelY() + TITLE_OFFSET) * scale};
			});
			context.getInput().setCursorPos(title[0], title[1]);
			context.waitTicks(2);
			context.takeScreenshot("packettools-container");
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTicks(5);
			String clipboard = context.computeOnClient(client -> kernel.platform().client().system().clipboard());
			if (clipboard == null || !clipboard.contains("container.crafting")) {
				throw new AssertionError("Clicking the container info copied " + clipboard);
			}
			this.close(context);
		}
		context.waitTicks(20);
		this.expectConnection(connections, ConnectionStep.CLOSED);
	}

	private void expectConnection(List<ConnectionEvent> seen, ConnectionStep... steps) {
		for (ConnectionStep step : steps) {
			if (seen.stream().noneMatch(event -> event.step() == step)) {
				throw new AssertionError("The connection watch missed " + step + ", saw " + seen.stream().map(event -> "#" + event.connection() + " " + event.step()).toList());
			}
		}
	}

	private String read(Path path) {
		try {
			return Files.isRegularFile(path) ? Files.readString(path, StandardCharsets.UTF_8) : "";
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private void expectChannel(List<ChannelMessage> seen, boolean incoming, byte[] data, String what) {
		for (ChannelMessage message : seen) {
			if (message.incoming() == incoming && message.channel().equals(CHANNEL) && Arrays.equals(message.data(), data) && message.size() == data.length) {
				return;
			}
		}
		throw new AssertionError("The channel log missed " + what + ", saw " + seen.stream().map(message -> (message.incoming() ? "in " : "out ") + message.channel() + " " + message.size()).toList());
	}

	private void expectPacket(List<PacketMessage> seen, boolean incoming, String name, String field) {
		for (PacketMessage message : seen) {
			if (message.incoming() == incoming && message.name().equals(name) && message.detailed() && PacketFieldUtil.text(message.fields()).contains(field)) {
				return;
			}
		}
		throw new AssertionError("The packet log missed " + (incoming ? "incoming " : "outgoing ") + name + " with '" + field + "', saw " + seen.stream().filter(message -> message.name().equals(name)).map(PacketMessage::fields).toList());
	}

	private void expectBundle(List<PacketMessage> seen, String... parts) {
		for (int i = 0; i + parts.length < seen.size(); i++) {
			PacketMessage header = seen.get(i);
			if (!header.bundleHeader() || !header.name().equals("minecraft:bundle") || header.bundle().size() != parts.length || !PacketFieldUtil.text(header.fields()).contains(parts[0])) {
				continue;
			}
			for (int part = 0; part < parts.length; part++) {
				PacketMessage message = seen.get(i + 1 + part);
				if (!message.name().equals(parts[part]) || message.bundleId() != header.bundleId() || message.bundle().index() != part) {
					throw new AssertionError("Bundle part " + part + " was " + message.name() + " " + message.bundle());
				}
			}
			return;
		}
		throw new AssertionError("The packet log missed the bundle, saw " + seen.stream().map(message -> message.name() + " " + message.bundle()).toList());
	}

	private void expectScreen(ClientGameTestContext context, Kernel kernel, String command, String name) {
		context.runOnClient(client -> kernel.platform().client().commands().send(command));
		context.waitTicks(10);
		this.expectShown(context, name, "/" + command);
	}

	private void expectShown(ClientGameTestContext context, String name, String what) {
		String shown = context.computeOnClient(client -> {
			Object screen = this.screen(client);
			if (!(screen instanceof HostScreen)) {
				return null;
			}
			HostScreen host = (HostScreen) screen;
			return host.ui().getClass().getSimpleName() + (host.parent() == null ? "" : " over " + host.parent().getClass().getSimpleName());
		});
		if (!name.equals(shown)) {
			throw new AssertionError(what + " opened " + shown);
		}
	}

	private void clickTool(ClientGameTestContext context, Kernel kernel, String id) {
		double[] point = context.computeOnClient(client -> {
			UiScreen ui = ((HostScreen) this.screen(client)).ui();
			Widget strip = ui.children().stream().filter(ToolStrip.class::isInstance).findFirst().orElseThrow(() -> new AssertionError("No tool strip on " + ui.getClass().getSimpleName()));
			List<ToolTab> tools = kernel.registries().get(ToolTab.REGISTRY).values();
			int index = kernel.registries().get(ToolTab.REGISTRY).ids().indexOf(id);
			if (index < 0) {
				throw new AssertionError("No tool tab " + id);
			}
			int x = strip.x();
			for (int i = 0; i < index; i++) {
				x += ui.host().textWidth(tools.get(i).label()) + TOOL_TAB_EXTRA;
			}
			double scale = client.getWindow().getGuiScale();
			return new double[] {(x + 8) * scale, (strip.y() + strip.height() / 2.0) * scale};
		});
		context.getInput().setCursorPos(point[0], point[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(10);
	}

	private void clickWidget(ClientGameTestContext context, Class<? extends Widget> type, double across, int down) {
		double[] point = context.computeOnClient(client -> {
			UiScreen ui = ((HostScreen) this.screen(client)).ui();
			Widget widget = ui.children().stream().filter(type::isInstance).findFirst().orElseThrow(() -> new AssertionError("No " + type.getSimpleName() + " on " + ui.getClass().getSimpleName()));
			double scale = client.getWindow().getGuiScale();
			int y = down < 0 ? widget.y() + widget.height() + down : widget.y() + down;
			return new double[] {(widget.x() + widget.width() * across) * scale, y * scale};
		});
		context.getInput().setCursorPos(point[0], point[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(5);
	}

	private void clickIn(ClientGameTestContext context, Class<? extends WidgetGroup> parent, Class<? extends Widget> type, double across, int down) {
		double[] point = context.computeOnClient(client -> {
			UiScreen ui = ((HostScreen) this.screen(client)).ui();
			WidgetGroup group = ui.children().stream().filter(parent::isInstance).map(parent::cast).findFirst().orElseThrow(() -> new AssertionError("No " + parent.getSimpleName() + " on " + ui.getClass().getSimpleName()));
			Widget widget = group.children().stream().filter(type::isInstance).findFirst().orElseThrow(() -> new AssertionError("No " + type.getSimpleName() + " in " + parent.getSimpleName()));
			double scale = client.getWindow().getGuiScale();
			return new double[] {(widget.x() + widget.width() * across) * scale, (widget.y() + down) * scale};
		});
		context.getInput().setCursorPos(point[0], point[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(5);
	}

	private void freeze() {
		try {
			Thread.sleep(FREEZE_MS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	private void write(Path path, String text) {
		try {
			Files.createDirectories(path.getParent());
			Files.writeString(path, text, StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private PacketsScreen packets(Minecraft client) {
		return (PacketsScreen) ((HostScreen) this.screen(client)).ui();
	}

	private int viewed(Minecraft client, boolean file) {
		PacketsScreen screen = this.packets(client);
		if (screen.viewing() != file) {
			throw new AssertionError(file ? "The packets screen still shows the live log" : "Back to live kept the saved log");
		}
		return screen.log().messages().size();
	}

	private void close(ClientGameTestContext context) {
		context.setScreen(() -> null);
		context.waitTicks(2);
	}

	private Object screen(Minecraft client) {
		//? if >=26.2 {
		return client.gui.screen();
		//?} else
		//return client.screen;
	}
}
