package com.nick22985.packettools.packets;

import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.CommandUtil;
import com.nick22985.packettools.packets.rate.PacketRate;
import com.nick22985.packettools.packets.util.PacketLogFileUtil;
import java.io.IOException;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class PacketsCommands {
	private final ModuleContext ctx;
	private final PacketSettings settings;
	private final PacketLog log;
	private final PacketRate rate;
	private final PacketLogStore store;

	public PacketsCommands(ModuleContext ctx, PacketSettings settings, PacketLog log, PacketRate rate, PacketLogStore store) {
		this.ctx = ctx;
		this.settings = settings;
		this.log = log;
		this.rate = rate;
		this.store = store;
	}

	public void register() {
		this.ctx.client().commands().register(CommandNode.literal("packets").executes(context -> CommandUtil.later(this.ctx, this::open))
			.then(CommandNode.literal("rate").executes(context -> CommandUtil.later(this.ctx, this::openRate)))
			.then(CommandNode.literal("save").executes(this::save)
				.then(CommandNode.argument("name", ArgSpec.word()).executes(this::save)))
			.then(CommandNode.literal("open")
				.then(CommandNode.argument("name", ArgSpec.word().suggest(this.store::list)).executes(this::openSaved))));
	}

	public void open() {
		this.ctx.client().screens().open(this.screen());
	}

	public void openRate() {
		PacketsScreen screen = this.screen();
		screen.tab(PacketsScreen.TAB_RATE);
		this.ctx.client().screens().open(screen);
	}

	private PacketsScreen screen() {
		return new PacketsScreen(this.ctx, this.settings, this.log, this.rate, this.store);
	}

	private void save(CommandContext context) {
		long now = System.currentTimeMillis();
		String server = this.ctx.client().world().serverAddress();
		String name = context.has("name") ? context.string("name") : PacketLogFileUtil.fileName(server, now);
		try {
			String file = this.store.save(name, this.log.snapshot(server, now, this.rate));
			context.feedback(this.ctx.tr("saved.command", this.log.size(), file));
		} catch (IOException e) {
			context.error(Text.literal(String.valueOf(e.getMessage())));
		}
	}

	private void openSaved(CommandContext context) {
		String name = context.string("name");
		SavedLog saved;
		try {
			saved = this.store.load(name);
		} catch (IOException | JsonException e) {
			context.error(this.ctx.tr("open.missing", name, String.valueOf(e.getMessage())));
			return;
		}
		CommandUtil.later(this.ctx, () -> {
			PacketsScreen screen = this.screen();
			screen.view(Text.literal(name), name, saved);
			this.ctx.client().screens().open(screen);
		});
	}
}
