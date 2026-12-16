package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.Sources;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.BlockPos;
import com.nick22985.lib.text.ClickAction;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.HoverEvent;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ForensicsCommandUtil {
	public static final String CORE = "forensics.forensics.";
	public static final int PAGE_SIZE = 10;

	private ForensicsCommandUtil() {
	}

	public static Text error(String key, Object... args) {
		return Text.translatable(CORE + "error." + key, args);
	}

	public static Text message(String key, Object... args) {
		return Text.translatable(CORE + key, args);
	}

	public static String server(ModuleContext ctx) throws CommandException {
		String server = ctx.services().get(Sessions.class).server();
		if (server == null) {
			throw new CommandException(error("no_server"));
		}
		return server;
	}

	public static Session session(ModuleContext ctx) throws CommandException {
		Session session = ctx.services().get(Sessions.class).active();
		if (session == null) {
			throw new CommandException(error("no_server"));
		}
		return session;
	}

	public static Edit selected(ModuleContext ctx) throws CommandException {
		Edit edit = ctx.services().get(Selection.class).edit();
		if (edit == null) {
			throw new CommandException(error("no_selection"));
		}
		return edit;
	}

	public static LogSource source(ModuleContext ctx) throws CommandException {
		if (!ctx.services().get(ForensicsSettings.class).on()) {
			throw new CommandException(error("off"));
		}
		LogSource source = ctx.services().get(Sources.class).active();
		if (source == null) {
			throw new CommandException(error("no_source"));
		}
		return source;
	}

	public static Edit find(Sessions sessions, String server, BlockPos pos, long millis, String player) {
		for (Session session : sessions.all()) {
			if (!session.key().server().equals(server)) {
				continue;
			}
			for (Edit edit : session.store().at(pos)) {
				if (edit.time().toEpochMilli() == millis && edit.player().equalsIgnoreCase(player)) {
					return edit;
				}
			}
		}
		return null;
	}

	public static Session sessionOf(Sessions sessions, String server, Edit edit) {
		for (Session session : sessions.all()) {
			if (session.key().server().equals(server) && session.store().contains(edit)) {
				return session;
			}
		}
		return null;
	}

	public static List<String> players(ModuleContext ctx) {
		Session session = ctx.services().get(Sessions.class).active();
		return session == null ? List.of() : new ArrayList<>(session.store().players().keySet());
	}

	public static Text heading(Text text) {
		return text.withStyle(Style.EMPTY.withColor(Formatting.GOLD).withBold(true));
	}

	public static Text info(Text text) {
		return text.withStyle(Style.EMPTY.withColor(Formatting.GRAY));
	}

	public static Text run(String label, String command, Text hover, Formatting colour) {
		return Text.literal(label, Style.EMPTY.withColor(colour).withClickEvent(new ClickEvent(ClickAction.RUN_COMMAND, command)).withHoverEvent(HoverEvent.showText(hover)));
	}

	public static Text run(Text label, String command, Text hover, Formatting colour) {
		return label.withStyle(Style.EMPTY.withColor(colour).withClickEvent(new ClickEvent(ClickAction.RUN_COMMAND, command)).withHoverEvent(HoverEvent.showText(hover)));
	}

	public static Text suggest(String label, String command, Text hover, Formatting colour) {
		return Text.literal(label, Style.EMPTY.withColor(colour).withClickEvent(new ClickEvent(ClickAction.SUGGEST_COMMAND, command)).withHoverEvent(HoverEvent.showText(hover)));
	}

	public static Text paging(ModuleContext ctx, Text message) {
		return Text.join(List.of(
			info(message),
			Text.literal(" "),
			run(ctx.tr("paging.stop"), Forensics.ROOT + " cancel", ctx.tr("paging.stop.desc"), Formatting.RED),
			Text.literal(" "),
			run(ctx.tr("paging.off"), Forensics.ROOT + " autopage off", ctx.tr("paging.off.desc"), Formatting.GOLD),
			Text.literal(" "),
			run(ctx.tr("paging.legend"), Forensics.ROOT + " legend", ctx.tr("paging.legend.desc"), Formatting.AQUA)));
	}

	public static Text toggle(boolean on) {
		return message(on ? "state.on" : "state.off").withStyle(Style.EMPTY.withColor(on ? Formatting.GREEN : Formatting.RED));
	}

	public static Boolean state(String value, boolean current) {
		if (value == null || value.isEmpty()) {
			return !current;
		}
		return value.equalsIgnoreCase("on") || value.equalsIgnoreCase("true");
	}
}
