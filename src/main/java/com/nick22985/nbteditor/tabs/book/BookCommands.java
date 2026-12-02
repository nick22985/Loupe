package com.nick22985.nbteditor.tabs.book;

import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandContribution;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.data.BookContent;
import com.nick22985.lib.data.BookField;
import com.nick22985.lib.data.GameVersion;
import com.nick22985.lib.data.ItemFields;
import com.nick22985.nbteditor.api.editor.EditorService;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.nbt.CompoundTag;
import com.nick22985.nbteditor.api.target.Target;
import com.nick22985.lib.util.BookUtil;
import com.nick22985.lib.util.CommandUtil;
import com.nick22985.nbteditor.api.util.TargetCommandUtil;
import com.nick22985.lib.util.ErrorUtil;
import com.nick22985.lib.util.ItemStackUtil;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class BookCommands {
	private final ModuleContext ctx;

	public BookCommands(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public void register() {
		CommandNode node = CommandNode.literal(BookTab.ID).executes(context -> TargetCommandUtil.openEditor(this.ctx, TargetCommandUtil.heldOrTargeted(this.ctx), BookTab.ID))
			.then(CommandNode.literal("new").executes(this::create))
			.then(CommandNode.literal("make_writable").executes(this::makeWritable));
		CommandUtil.contribute(this.ctx, CommandContribution.FACTORY, node, "b");
	}

	private void create(CommandContext context) throws CommandException {
		GameVersion version = CommandUtil.version(this.ctx);
		EditorService editor = CommandUtil.service(this.ctx, EditorService.class);
		Target target = TargetCommandUtil.newHeld(this.ctx, BookField.WRITTEN);
		CompoundTag tag = ItemStackUtil.create(BookField.WRITTEN, 1, version);
		ItemFields.BOOK.write(tag, version, BookContent.empty(true));
		target.save(tag).whenComplete((ignored, failure) -> this.ctx.platform().scheduler().client(() -> {
			if (failure != null) {
				context.error(ErrorUtil.message(failure));
			} else {
				editor.open(target, BookTab.ID);
			}
		}));
	}

	private void makeWritable(CommandContext context) throws CommandException {
		if (!BookUtil.written(CommandUtil.heldItem(this.ctx).tag())) {
			throw new CommandException(this.ctx.tr("command.make_writable.not_written"));
		}
		GameVersion version = CommandUtil.version(this.ctx);
		TargetCommandUtil.editHeld(this.ctx, context, tag -> BookUtil.convert(tag, version), this.ctx.tr("command.make_writable.done"));
	}
}
