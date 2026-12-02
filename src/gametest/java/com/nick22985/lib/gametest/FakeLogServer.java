package com.nick22985.lib.gametest;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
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
	private final String root;
	private final Function<String, List<String>> replies;
	private final List<String> received = new ArrayList<>();

	public FakeLogServer(String root, Function<String, List<String>> replies) {
		this.root = root;
		this.replies = replies;
	}

	public void install(MinecraftServer server) {
		Commands commands = server.getCommands();
		commands.getDispatcher().register(Commands.literal(this.root)
			.executes(context -> this.reply(context.getSource(), ""))
			.then(Commands.argument(ARGS, StringArgumentType.greedyString()).executes(context -> this.reply(context.getSource(), StringArgumentType.getString(context, ARGS)))));
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			commands.sendCommands(player);
		}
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
