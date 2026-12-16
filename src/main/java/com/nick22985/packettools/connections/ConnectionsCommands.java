package com.nick22985.packettools.connections;

import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.ConnectionEvent;
import com.nick22985.lib.platform.ConnectionStep;
import com.nick22985.lib.text.ClickAction;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.HoverEvent;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.CommandUtil;
import com.nick22985.packettools.connections.util.ConnectionTextUtil;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/15/26 for NBT-Editor
 */
public final class ConnectionsCommands {
	private static final int SHOWN = 20;
	private static final int HOVER_FRAMES = 15;
	private static final String OPEN_COMMAND = "/connections open";

	private final ModuleContext ctx;
	private final ConnectionWatch watch;

	public ConnectionsCommands(ModuleContext ctx, ConnectionWatch watch) {
		this.ctx = ctx;
		this.watch = watch;
	}

	public void register() {
		this.ctx.client().commands().register(CommandNode.literal("connections").executes(context -> CommandUtil.later(this.ctx, this::open))
			.then(CommandNode.literal("list").executes(this::list))
			.then(CommandNode.literal("open").executes(this::openFile)));
	}

	public void open() {
		this.ctx.client().screens().open(new ConnectionsScreen(this.ctx, this.watch));
	}

	private void list(CommandContext context) {
		List<ConnectionRow> rows = this.watch.rows();
		if (rows.isEmpty()) {
			context.feedback(this.ctx.tr("list.none"));
			return;
		}
		context.feedback(this.ctx.tr("list.header").withStyle(Style.EMPTY.withColor(Formatting.GOLD)));
		for (ConnectionRow row : rows.subList(Math.max(0, rows.size() - SHOWN), rows.size())) {
			context.feedback(this.line(row));
		}
		Style link = Style.EMPTY.withColor(Formatting.AQUA).withUnderlined(true)
			.withClickEvent(new ClickEvent(ClickAction.RUN_COMMAND, OPEN_COMMAND))
			.withHoverEvent(HoverEvent.showText(Text.literal(this.watch.file().toString())));
		context.feedback(this.ctx.tr("list.file", Text.literal(OPEN_COMMAND, link)));
	}

	private Text line(ConnectionRow row) {
		ConnectionEvent event = row.event();
		Formatting color = switch (event.step()) {
			case JOIN -> Formatting.GREEN;
			case LOGIN, LOGGED_IN -> Formatting.AQUA;
			case STATUS -> Formatting.DARK_GRAY;
			case DISCONNECT, ERROR -> Formatting.RED;
			default -> Formatting.GRAY;
		};
		List<Text> parts = new ArrayList<>();
		parts.add(Text.literal(ConnectionTextUtil.time(event.time()) + " ", Style.EMPTY.withColor(Formatting.DARK_GRAY)));
		parts.add(Text.literal((event.connection() == 0 ? "--" : "#" + event.connection()) + " ", Style.EMPTY.withColor(Formatting.WHITE)));
		parts.add(this.ctx.tr(ConnectionTextUtil.stepKey(event.step())).withStyle(Style.EMPTY.withColor(color)));
		if (event.address() != null && event.step() != ConnectionStep.CLOSED) {
			parts.add(Text.literal(" " + event.address(), Style.EMPTY.withColor(Formatting.GRAY)));
		}
		if (event.detail() != null) {
			parts.add(Text.literal(": " + event.detail(), Style.EMPTY.withColor(Formatting.YELLOW)));
		}
		if (row.origin() != null) {
			parts.add(Text.literal(" ", Style.EMPTY));
			parts.add(this.ctx.tr("list.from", row.origin()).withStyle(Style.EMPTY.withColor(Formatting.LIGHT_PURPLE)));
		}
		Text line = Text.join(parts);
		if (event.stack().isEmpty()) {
			return line;
		}
		StringBuilder hover = new StringBuilder(this.ctx.client().chat().resolve(this.ctx.tr("list.thread", event.thread())).plain());
		for (String frame : event.stack().subList(0, Math.min(HOVER_FRAMES, event.stack().size()))) {
			hover.append('\n').append(frame);
		}
		return line.withStyle(Style.EMPTY.withHoverEvent(HoverEvent.showText(Text.literal(hover.toString()))));
	}

	private void openFile(CommandContext context) {
		if (!Files.isRegularFile(this.watch.file())) {
			context.feedback(this.ctx.tr("list.none"));
			return;
		}
		this.ctx.client().system().openFile(this.watch.file());
	}
}
