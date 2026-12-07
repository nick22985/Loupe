package com.nick22985.packettools.channels;

import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.ChannelService;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.CommandUtil;
import java.util.Set;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class ChannelsCommands {
	private final ModuleContext ctx;
	private final ChannelLog log;

	public ChannelsCommands(ModuleContext ctx, ChannelLog log) {
		this.ctx = ctx;
		this.log = log;
	}

	public void register() {
		this.ctx.client().commands().register(CommandNode.literal("channels").executes(context -> CommandUtil.later(this.ctx, this::open))
			.then(CommandNode.literal("list").executes(this::list)));
	}

	public void open() {
		this.ctx.client().screens().open(new ChannelsScreen(this.ctx, this.log));
	}

	private void list(CommandContext context) {
		ChannelService channels = this.ctx.client().channels();
		context.feedback(this.ctx.tr("list.server", channels.serverChannels().size(), this.names(channels.serverChannels())));
		context.feedback(this.ctx.tr("list.client", channels.clientChannels().size(), this.names(channels.clientChannels())));
	}

	private Text names(Set<String> names) {
		return names.isEmpty() ? this.ctx.tr("list.none") : Text.literal(String.join(", ", names));
	}
}
