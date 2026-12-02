package com.nick22985.forensics.reports;

import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.SessionArchive;
import com.nick22985.forensics.api.SessionFiles;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.ClickAction;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.HoverEvent;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.CommandUtil;
import java.io.IOException;
import java.nio.file.Path;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ReportCommands {
	private final ModuleContext ctx;
	private final ReportWriter writer;

	public ReportCommands(ModuleContext ctx, ReportWriter writer) {
		this.ctx = ctx;
		this.writer = writer;
	}

	public void register() {
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("report").executes(context -> this.report(context, true))
			.then(CommandNode.argument("name", ArgSpec.word()).executes(context -> this.report(context, true))
				.then(CommandNode.literal("noscreenshot").executes(context -> this.report(context, false)))));
	}

	private void report(CommandContext context, boolean screenshot) throws CommandException {
		String server = ForensicsCommandUtil.server(this.ctx);
		String name = context.has("name") ? context.string("name") : this.ctx.services().get(SessionArchive.class).defaultName(server);
		if (!this.ctx.services().get(SessionFiles.class).validName(name)) {
			throw new CommandException(ForensicsCommandUtil.error("bad_name", name));
		}
		Path folder;
		try {
			folder = this.writer.create(name, screenshot);
		} catch (IOException e) {
			throw new CommandException(ForensicsCommandUtil.error("io", e.getMessage()));
		}
		if (folder == null) {
			throw new CommandException(this.ctx.tr("error.empty"));
		}
		context.feedback(this.ctx.tr("written", this.link(folder)));
	}

	private Text link(Path folder) {
		Style style = Style.EMPTY.withColor(Formatting.AQUA).withUnderlined(true)
			.withClickEvent(new ClickEvent(ClickAction.OPEN_FILE, folder.toAbsolutePath().toString()))
			.withHoverEvent(HoverEvent.showText(this.ctx.tr("open")));
		return Text.literal(folder.getFileName().toString(), style);
	}
}
