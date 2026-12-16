package com.nick22985.forensics.core.commands;

import com.nick22985.forensics.api.Undo;
import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.PlayerFilter;
import com.nick22985.forensics.api.ServerClock;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.api.util.ItemUtil;
import com.nick22985.forensics.api.util.TimeUtil;
import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandExecutor;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.CommandUtil;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class EditCommands {
	private final ModuleContext ctx;

	public EditCommands(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public void register() {
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("edits").executes(this::list)
			.then(CommandNode.literal("list").executes(this::list))
			.then(CommandNode.literal("hide").then(this.player(context -> this.hide(context, true))))
			.then(CommandNode.literal("show").then(this.player(context -> this.hide(context, false))))
			.then(CommandNode.literal("remove").then(this.player(this::remove))));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("filter").executes(this::filterList)
			.then(CommandNode.literal("list").executes(this::filterList))
			.then(CommandNode.literal("clear").executes(this::filterClear))
			.then(CommandNode.literal("add").then(this.player(context -> this.filter(context, true))))
			.then(CommandNode.literal("remove").then(this.player(context -> this.filter(context, false)))));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("items").executes(this::items)
			.then(CommandNode.literal("clear").executes(this::itemsClear))
			.then(CommandNode.literal("only").then(CommandNode.argument("name", ArgSpec.greedy().suggest((context, remaining) -> this.itemNames())).executes(this::itemsOnly))));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("window").executes(this::windowShow)
			.then(CommandNode.literal("clear").executes(this::windowClear))
			.then(CommandNode.argument("from", ArgSpec.string()).executes(this::window)
				.then(CommandNode.argument("to", ArgSpec.string()).executes(this::window))));
	}

	private CommandNode player(CommandExecutor executor) {
		return CommandNode.argument("player", ArgSpec.word().suggest((context, remaining) -> ForensicsCommandUtil.players(this.ctx))).executes(executor);
	}

	private void list(CommandContext context) throws CommandException {
		Session session = ForensicsCommandUtil.session(this.ctx);
		Map<String, Integer> players = session.store().players();
		context.feedback(ForensicsCommandUtil.heading(this.ctx.tr("edits.title", session.store().size(), players.size())));
		for (Map.Entry<String, Integer> entry : players.entrySet()) {
			boolean hidden = session.filter().hidden(entry.getKey());
			String name = entry.getKey();
			context.feedback(Text.join(List.of(
				Text.literal(name + " ", Style.EMPTY.withColor(hidden ? Formatting.DARK_GRAY : Formatting.YELLOW)),
				Text.literal(entry.getValue() + " ", Style.EMPTY.withColor(Formatting.GRAY)),
				ForensicsCommandUtil.run(hidden ? "[show]" : "[hide]", Forensics.ROOT + " edits " + (hidden ? "show " : "hide ") + name, this.ctx.tr(hidden ? "edits.show" : "edits.hide"), Formatting.AQUA),
				Text.literal(" "),
				ForensicsCommandUtil.run("[remove]", Forensics.ROOT + " edits remove " + name, this.ctx.tr("edits.remove"), Formatting.RED))));
		}
	}

	private void hide(CommandContext context, boolean hide) throws CommandException {
		Session session = ForensicsCommandUtil.session(this.ctx);
		String player = context.string("player");
		if (hide) {
			this.ctx.services().get(Undo.class).hide(session, player, ForensicsCommandUtil.message("undo.hide", player));
		} else {
			session.filter().show(player);
		}
		context.feedback(this.ctx.tr(hide ? "edits.hidden" : "edits.shown", player));
	}

	private void remove(CommandContext context) throws CommandException {
		Session session = ForensicsCommandUtil.session(this.ctx);
		String player = context.string("player");
		context.feedback(this.ctx.tr("edits.removed", this.ctx.services().get(Undo.class).removePlayer(session, player, ForensicsCommandUtil.message("undo.remove_player", player)), player));
	}

	private void filterList(CommandContext context) throws CommandException {
		PlayerFilter filter = ForensicsCommandUtil.session(this.ctx).filter();
		if (filter.accepted().isEmpty()) {
			context.feedback(this.ctx.tr("filter.everyone"));
			return;
		}
		context.feedback(this.ctx.tr("filter.list", String.join(", ", filter.accepted())));
	}

	private void filterClear(CommandContext context) throws CommandException {
		this.ctx.services().get(Undo.class).clearAccepted(ForensicsCommandUtil.session(this.ctx), ForensicsCommandUtil.message("undo.filter"));
		context.feedback(this.ctx.tr("filter.everyone"));
	}

	private void filter(CommandContext context, boolean add) throws CommandException {
		PlayerFilter filter = ForensicsCommandUtil.session(this.ctx).filter();
		String player = context.string("player");
		if (add) {
			filter.accept(player);
		} else {
			filter.unaccept(player);
		}
		this.filterList(context);
	}

	private void items(CommandContext context) throws CommandException {
		Session session = ForensicsCommandUtil.session(this.ctx);
		Map<String, Integer> items = ItemUtil.names(session.store().edits());
		String only = session.filter().item();
		context.feedback(ForensicsCommandUtil.heading(this.ctx.tr("items.title", items.size())));
		if (only != null) {
			context.feedback(Text.join(List.of(this.ctx.tr("items.only", only), Text.literal(" "),
				ForensicsCommandUtil.run("[clear]", Forensics.ROOT + " items clear", this.ctx.tr("items.clear"), Formatting.RED))));
		}
		if (items.isEmpty()) {
			context.feedback(this.ctx.tr("items.none"));
			return;
		}
		for (Map.Entry<String, Integer> entry : items.entrySet()) {
			context.feedback(Text.join(List.of(
				Text.literal(entry.getKey() + " ", Style.EMPTY.withColor(Formatting.AQUA)),
				Text.literal(entry.getValue() + " ", Style.EMPTY.withColor(Formatting.GRAY)),
				ForensicsCommandUtil.run("[only]", Forensics.ROOT + " items only " + entry.getKey(), this.ctx.tr("items.only.desc"), Formatting.YELLOW))));
		}
	}

	private void itemsOnly(CommandContext context) throws CommandException {
		String name = context.string("name");
		ForensicsCommandUtil.session(this.ctx).filter().item(name);
		context.feedback(this.ctx.tr("items.only", name));
	}

	private void itemsClear(CommandContext context) throws CommandException {
		ForensicsCommandUtil.session(this.ctx).filter().item(null);
		context.feedback(this.ctx.tr("items.cleared"));
	}

	private List<String> itemNames() {
		Session session = this.ctx.services().get(Sessions.class).active();
		return session == null ? List.of() : List.copyOf(ItemUtil.names(session.store().edits()).keySet());
	}

	private void window(CommandContext context) throws CommandException {
		Session session = ForensicsCommandUtil.session(this.ctx);
		ZoneId zone = this.ctx.services().get(ServerClock.class).zone();
		Instant now = Instant.now();
		Instant from = TimeUtil.point(context.string("from"), now, zone);
		Instant to = context.has("to") ? TimeUtil.point(context.string("to"), now, zone) : now;
		if (from == null || to == null) {
			throw new CommandException(ForensicsCommandUtil.error("bad_time", context.has("to") && to == null ? context.string("to") : context.string("from")));
		}
		if (from.isAfter(to)) {
			Instant swap = from;
			from = to;
			to = swap;
		}
		session.filter().window(from, to);
		this.windowShow(context);
	}

	private void windowClear(CommandContext context) throws CommandException {
		ForensicsCommandUtil.session(this.ctx).filter().clearWindow();
		context.feedback(this.ctx.tr("window.none"));
	}

	private void windowShow(CommandContext context) throws CommandException {
		PlayerFilter filter = ForensicsCommandUtil.session(this.ctx).filter();
		if (filter.from() == null && filter.to() == null) {
			context.feedback(this.ctx.tr("window.none"));
			return;
		}
		ZoneId zone = ZoneId.systemDefault();
		context.feedback(this.ctx.tr("window.show", filter.from() == null ? "-" : TimeUtil.shortTime(filter.from(), zone), filter.to() == null ? "-" : TimeUtil.shortTime(filter.to(), zone)));
	}
}
