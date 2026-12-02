package com.nick22985.forensics.core.commands;

import com.nick22985.forensics.api.Undo;
import com.nick22985.lib.text.Text;
import com.nick22985.forensics.api.Cursor;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.Teleporter;
import com.nick22985.forensics.api.util.EditTextUtil;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.BlockPos;
import com.nick22985.lib.util.CommandUtil;
import java.time.Instant;
import java.time.ZoneId;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class SelectionCommands {
	private final ModuleContext ctx;

	public SelectionCommands(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public void register() {
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("select")
			.then(CommandNode.argument("n", ArgSpec.integer(1, Integer.MAX_VALUE)).executes(this::select)));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("tp").executes(context -> this.teleport(context, 0))
			.then(CommandNode.literal("next").executes(context -> this.teleport(context, 1)))
			.then(CommandNode.literal("prev").executes(context -> this.teleport(context, -1)))
			.then(CommandNode.argument("n", ArgSpec.integer(1, Integer.MAX_VALUE)).executes(this::teleportTo)));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("cursor")
			.then(CommandNode.literal("next").executes(context -> this.step(context, 1)))
			.then(CommandNode.literal("prev").executes(context -> this.step(context, -1))));
		CommandNode pick = CommandNode.argument("player", ArgSpec.word()).executes(context -> this.pick(context, false))
			.then(CommandNode.literal("tp").executes(context -> this.pick(context, true)));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("pick").then(CommandUtil.coordinates(null, CommandNode.argument("time", ArgSpec.word()).then(pick))));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("clear").executes(this::clear));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("undo").executes(this::undo));
	}

	public void teleport(Edit edit) {
		this.ctx.services().get(Teleporter.class).teleport(edit.pos(), edit.world());
	}

	private void select(CommandContext context) throws CommandException {
		ForensicsCommandUtil.session(this.ctx);
		if (!this.ctx.services().get(Cursor.class).select(context.integer("n"))) {
			throw new CommandException(ForensicsCommandUtil.error("no_edit", context.integer("n")));
		}
		this.report(context);
	}

	private void teleport(CommandContext context, int direction) throws CommandException {
		if (direction != 0 && !this.ctx.services().get(Cursor.class).step(direction)) {
			throw new CommandException(ForensicsCommandUtil.error(direction > 0 ? "no_next" : "no_prev"));
		}
		Edit edit = ForensicsCommandUtil.selected(this.ctx);
		this.teleport(edit);
		this.report(context);
	}

	private void teleportTo(CommandContext context) throws CommandException {
		this.select(context);
		this.teleport(ForensicsCommandUtil.selected(this.ctx));
	}

	private void step(CommandContext context, int direction) throws CommandException {
		if (!this.ctx.services().get(Cursor.class).step(direction)) {
			throw new CommandException(ForensicsCommandUtil.error(direction > 0 ? "no_next" : "no_prev"));
		}
		this.report(context);
	}

	private void pick(CommandContext context, boolean teleport) throws CommandException {
		String server = ForensicsCommandUtil.server(this.ctx);
		BlockPos pos = CommandUtil.position(this.ctx, context).block();
		long millis;
		try {
			millis = Long.parseLong(context.string("time"));
		} catch (NumberFormatException e) {
			throw new CommandException(ForensicsCommandUtil.error("no_edit_at", EditTextUtil.coords(pos)));
		}
		Sessions sessions = this.ctx.services().get(Sessions.class);
		Edit edit = ForensicsCommandUtil.find(sessions, server, pos, millis, context.string("player"));
		Session session = edit == null ? null : ForensicsCommandUtil.sessionOf(sessions, server, edit);
		if (session == null) {
			throw new CommandException(ForensicsCommandUtil.error("no_edit_at", EditTextUtil.coords(pos)));
		}
		this.ctx.services().get(Selection.class).select(session, edit);
		if (teleport) {
			this.teleport(edit);
		}
		this.report(context);
	}

	private void clear(CommandContext context) throws CommandException {
		Session session = ForensicsCommandUtil.session(this.ctx);
		int size = session.store().size();
		this.ctx.services().get(Undo.class).clear(session, ForensicsCommandUtil.message("undo.clear", size));
		this.ctx.services().get(Selection.class).clear();
		context.feedback(this.ctx.tr("cleared", size));
	}

	private void undo(CommandContext context) throws CommandException {
		Text undone = this.ctx.services().get(Undo.class).undo();
		if (undone == null) {
			throw new CommandException(ForensicsCommandUtil.error("nothing_to_undo"));
		}
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr("undone", undone)));
	}

	private void report(CommandContext context) {
		Edit edit = this.ctx.services().get(Selection.class).edit();
		if (edit == null) {
			return;
		}
		Cursor cursor = this.ctx.services().get(Cursor.class);
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr("selected", cursor.index() + 1, cursor.visible().size(), EditTextUtil.summary(edit, ZoneId.systemDefault(), Instant.now()))));
	}
}
