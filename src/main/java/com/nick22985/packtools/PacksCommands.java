package com.nick22985.packtools;

import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.ReloadReport;
import com.nick22985.lib.util.CommandUtil;
import com.nick22985.packtools.util.PackFormatUtil;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PacksCommands {
	private final ModuleContext ctx;
	private final ReloadHistory history;

	public PacksCommands(ModuleContext ctx, ReloadHistory history) {
		this.ctx = ctx;
		this.history = history;
	}

	public void register() {
		this.ctx.client().commands().register(CommandNode.literal("packs").executes(context -> CommandUtil.later(this.ctx, this::open))
			.then(CommandNode.literal("reload").executes(context -> this.ctx.client().packs().reload()))
			.then(CommandNode.literal("last").executes(this::last)));
	}

	public void open() {
		this.ctx.client().screens().open(new PacksScreen(this.ctx, this.history));
	}

	private void last(CommandContext context) {
		List<ReloadRecord> records = this.history.records();
		if (records.isEmpty()) {
			context.feedback(this.ctx.tr("empty"));
			return;
		}
		ReloadReport report = records.get(0).report();
		context.feedback(this.ctx.tr("last", PackFormatUtil.duration(report.nanos()), PackFormatUtil.duration(report.longestFrameNanos()), PackFormatUtil.duration(report.stallNanos()),
			PackFormatUtil.bytes(report.heapPeak()), PackFormatUtil.bytes(records.get(0).atlasBytes())));
	}
}
