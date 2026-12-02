package com.nick22985.forensics.core.commands;

import com.nick22985.forensics.api.Undo;
import com.nick22985.forensics.api.Annotation;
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
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.LegacyTextSyntax;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.CommandUtil;
import java.time.Instant;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class AnnotationCommands {
	private final ModuleContext ctx;

	public AnnotationCommands(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public void register() {
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("anno").executes(this::list)
			.then(CommandNode.literal("list").executes(this::list))
			.then(CommandNode.literal("add").then(CommandNode.argument("text", ArgSpec.greedy()).executes(context -> this.add(context, false))))
			.then(CommandNode.literal("add-at-cursor").then(CommandNode.argument("text", ArgSpec.greedy()).executes(context -> this.add(context, true))))
			.then(CommandNode.literal("remove").then(CommandNode.argument("n", ArgSpec.integer(1, Integer.MAX_VALUE)).executes(this::remove)))
			.then(CommandNode.literal("tp").then(CommandNode.argument("n", ArgSpec.integer(1, Integer.MAX_VALUE)).executes(this::teleport)))
			.then(CommandNode.literal("clear").executes(this::clear)));
	}

	private void add(CommandContext context, boolean cursor) throws CommandException {
		String server = ForensicsCommandUtil.server(this.ctx);
		Sessions sessions = this.ctx.services().get(Sessions.class);
		BlockPos pos;
		String world;
		if (cursor) {
			Edit edit = ForensicsCommandUtil.selected(this.ctx);
			pos = edit.pos();
			world = this.ctx.services().get(Selection.class).session().key().dimension();
		} else {
			pos = this.ctx.client().player().position().block();
			world = sessions.dimension();
		}
		Annotation annotation = new Annotation(pos, world, Instant.now(), context.string("text"));
		sessions.annotate(server, annotation);
		context.feedback(this.ctx.tr("anno.added", EditTextUtil.coords(pos)));
	}

	private void list(CommandContext context) throws CommandException {
		Session session = ForensicsCommandUtil.session(this.ctx);
		List<Annotation> annotations = session.annotations().list();
		if (annotations.isEmpty()) {
			context.feedback(this.ctx.tr("anno.none"));
			return;
		}
		context.feedback(ForensicsCommandUtil.heading(this.ctx.tr("anno.title", annotations.size())));
		for (int i = 0; i < annotations.size(); i++) {
			Annotation annotation = annotations.get(i);
			int number = i + 1;
			context.feedback(Text.join(List.of(
				Text.literal(number + ". ", Style.EMPTY.withColor(Formatting.GRAY)),
				ForensicsCommandUtil.run(EditTextUtil.coords(annotation.pos()), Forensics.ROOT + " anno tp " + number, this.ctx.tr("anno.teleport"), Formatting.AQUA),
				Text.literal(" "),
				LegacyTextSyntax.INSTANCE.parse(annotation.text()),
				Text.literal(" "),
				ForensicsCommandUtil.run("[x]", Forensics.ROOT + " anno remove " + number, this.ctx.tr("anno.remove"), Formatting.RED))));
		}
	}

	private Annotation annotation(CommandContext context) throws CommandException {
		List<Annotation> annotations = ForensicsCommandUtil.session(this.ctx).annotations().list();
		int n = context.integer("n");
		if (n > annotations.size()) {
			throw new CommandException(ForensicsCommandUtil.error("no_annotation", n));
		}
		return annotations.get(n - 1);
	}

	private void remove(CommandContext context) throws CommandException {
		Annotation annotation = this.annotation(context);
		this.ctx.services().get(Undo.class).removeNote(ForensicsCommandUtil.session(this.ctx), context.integer("n") - 1, ForensicsCommandUtil.message("undo.note", EditTextUtil.coords(annotation.pos())));
		context.feedback(this.ctx.tr("anno.removed", EditTextUtil.coords(annotation.pos())));
	}

	private void teleport(CommandContext context) throws CommandException {
		Annotation annotation = this.annotation(context);
		this.ctx.services().get(Teleporter.class).teleport(annotation.pos(), annotation.world());
	}

	private void clear(CommandContext context) throws CommandException {
		Session session = ForensicsCommandUtil.session(this.ctx);
		int size = session.annotations().size();
		this.ctx.services().get(Undo.class).clearNotes(session, ForensicsCommandUtil.message("undo.notes", size));
		context.feedback(this.ctx.tr("anno.cleared", size));
	}
}
