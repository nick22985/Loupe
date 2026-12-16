package com.nick22985.lib.gametest;

import com.mojang.brigadier.CommandDispatcher;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
//? if >=26.4 {
/*import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.arguments.StringArgument;
*///?} else
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class FakeLogServer {
	private static final String ARGS = "args";
	//? if >=26.4 {
	/*private static final List<FakeLogServer> INSTALLED = new CopyOnWriteArrayList<>();

	static {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> INSTALLED.forEach(installed -> installed.register(dispatcher)));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> INSTALLED.clear());
	}
	*///?}
	private final String root;
	private final Function<String, List<String>> replies;
	private final List<String> received = new ArrayList<>();

	public FakeLogServer(String root, Function<String, List<String>> replies) {
		this.root = root;
		this.replies = replies;
	}

	public void install(MinecraftServer server) {
		//? if >=26.4 {
		/*INSTALLED.add(this);
		server.reloadResources(server.getPackRepository().getSelectedIds()).thenRun(() -> this.sendCommands(server));
		*///?} else {
		this.register(server.getCommands().getDispatcher());
		this.sendCommands(server);
		//?}
	}

	private void sendCommands(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			server.getCommands().sendCommands(player);
		}
	}

	private void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal(this.root)
			.executes(context -> this.reply(context.getSource(), ""))
			//? if >=26.4 {
			/*.then(Commands.argument(ARGS, StringArgument.greedyString()).executes(context -> this.reply(context.getSource(), StringArgument.getString(context, ARGS)))));
			*///?} else
			.then(Commands.argument(ARGS, StringArgumentType.greedyString()).executes(context -> this.reply(context.getSource(), StringArgumentType.getString(context, ARGS)))));
	}

	public synchronized List<String> received() {
		return List.copyOf(this.received);
	}

	public synchronized void clear() {
		this.received.clear();
	}

	public synchronized String last() {
		return this.received.isEmpty() ? null : this.received.get(this.received.size() - 1);
	}

	private int reply(CommandSourceStack source, String args) {
		synchronized (this) {
			this.received.add(args);
		}
		for (String line : this.replies.apply(args)) {
			source.sendSystemMessage(Component.literal(line));
		}
		return 1;
	}
}
