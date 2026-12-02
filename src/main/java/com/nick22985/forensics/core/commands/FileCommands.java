package com.nick22985.forensics.core.commands;

import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.SessionArchive;
import com.nick22985.forensics.api.SessionData;
import com.nick22985.forensics.api.SessionFiles;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.api.util.TimeUtil;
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
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class FileCommands {
	private static final String WILDCARD = "*";
	private static final String REPLACE = "replace";

	private final ModuleContext ctx;

	public FileCommands(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public void register() {
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("file").executes(this::list)
			.then(CommandNode.literal("list").executes(this::list)
				.then(CommandNode.argument("prefix", ArgSpec.word()).executes(this::list)))
			.then(CommandNode.literal("save").executes(this::save)
				.then(CommandNode.argument("name", ArgSpec.word()).executes(this::save)))
			.then(CommandNode.literal("load").then(this.name().executes(context -> this.load(context, false))
				.then(CommandNode.literal(REPLACE).executes(context -> this.load(context, true)))))
			.then(CommandNode.literal("delete").then(this.name().executes(this::delete)))
			.then(CommandNode.literal("expire").then(CommandNode.argument("age", ArgSpec.word().suggest(() -> List.of("7d", "30d", "12h"))).executes(this::expire)))
			.then(CommandNode.literal("import").then(CommandNode.argument("path", ArgSpec.greedy()).executes(this::importFile)))
			.then(CommandNode.literal("export").executes(this::export)
				.then(CommandNode.argument("name", ArgSpec.word()).executes(this::export))));
	}

	private CommandNode name() {
		return CommandNode.argument("name", ArgSpec.word().suggest(this::names));
	}

	private List<String> names(CommandContext context, String remaining) {
		String server = this.ctx.services().get(Sessions.class).server();
		if (server == null) {
			return List.of();
		}
		try {
			return this.ctx.services().get(SessionFiles.class).list(server, "");
		} catch (IOException e) {
			return List.of();
		}
	}

	private SessionFiles files() {
		return this.ctx.services().get(SessionFiles.class);
	}

	private void list(CommandContext context) throws CommandException {
		String server = ForensicsCommandUtil.server(this.ctx);
		List<String> names;
		try {
			names = this.files().list(server, context.has("prefix") ? context.string("prefix") : "");
		} catch (IOException e) {
			throw new CommandException(ForensicsCommandUtil.error("io", e.getMessage()));
		}
		if (names.isEmpty()) {
			context.feedback(this.ctx.tr("file.none"));
			return;
		}
		context.feedback(ForensicsCommandUtil.heading(this.ctx.tr("file.title", names.size(), server)));
		for (String name : names) {
			context.feedback(Text.join(List.of(
				Text.literal(name + " ", Style.EMPTY.withColor(Formatting.YELLOW)),
				ForensicsCommandUtil.run("[load]", Forensics.ROOT + " file load " + name, this.ctx.tr("file.load"), Formatting.GREEN),
				Text.literal(" "),
				ForensicsCommandUtil.suggest("[delete]", Forensics.ROOT + " file delete " + name, this.ctx.tr("file.delete"), Formatting.RED))));
		}
	}

	private SessionArchive archive() {
		return this.ctx.services().get(SessionArchive.class);
	}

	private void save(CommandContext context) throws CommandException {
		String server = ForensicsCommandUtil.server(this.ctx);
		if (this.archive().edits(server) == 0) {
			throw new CommandException(ForensicsCommandUtil.error("nothing_to_save"));
		}
		String name = context.has("name") ? context.string("name") : this.archive().defaultName(server);
		if (!this.files().validName(name)) {
			throw new CommandException(ForensicsCommandUtil.error("bad_name", name));
		}
		int edits;
		try {
			edits = this.archive().save(server, name);
		} catch (IOException e) {
			throw new CommandException(ForensicsCommandUtil.error("io", e.getMessage()));
		}
		context.feedback(this.ctx.tr("file.saved", edits, name));
	}

	private void load(CommandContext context, boolean replace) throws CommandException {
		String server = ForensicsCommandUtil.server(this.ctx);
		String name = context.string("name");
		if (!this.files().exists(server, name)) {
			throw new CommandException(ForensicsCommandUtil.error("no_file", name));
		}
		SessionData data;
		try {
			data = this.archive().load(server, name, replace);
		} catch (IOException e) {
			throw new CommandException(ForensicsCommandUtil.error("io", e.getMessage()));
		}
		this.warnings(context, data);
		context.feedback(this.ctx.tr("file.loaded", data.edits().size(), name));
	}

	private void warnings(CommandContext context, SessionData data) {
		if (!data.warnings().isEmpty()) {
			context.feedback(ForensicsCommandUtil.info(this.ctx.tr("file.warnings", data.warnings().size(), data.warnings().get(0))));
		}
	}

	private void delete(CommandContext context) throws CommandException {
		String server = ForensicsCommandUtil.server(this.ctx);
		String name = context.string("name");
		try {
			if (name.endsWith(WILDCARD)) {
				context.feedback(this.ctx.tr("file.deleted_many", this.files().deletePrefix(server, name.substring(0, name.length() - 1))));
				return;
			}
			if (!this.files().delete(server, name)) {
				throw new CommandException(ForensicsCommandUtil.error("no_file", name));
			}
		} catch (IOException e) {
			throw new CommandException(ForensicsCommandUtil.error("io", e.getMessage()));
		}
		context.feedback(this.ctx.tr("file.deleted", name));
	}

	private void expire(CommandContext context) throws CommandException {
		String server = ForensicsCommandUtil.server(this.ctx);
		Duration age = TimeUtil.duration(context.string("age"));
		if (age == null) {
			throw new CommandException(ForensicsCommandUtil.error("bad_time", context.string("age")));
		}
		try {
			context.feedback(this.ctx.tr("file.deleted_many", this.files().expire(server, Instant.now().minus(age))));
		} catch (IOException e) {
			throw new CommandException(ForensicsCommandUtil.error("io", e.getMessage()));
		}
	}

	private void importFile(CommandContext context) throws CommandException {
		String server = ForensicsCommandUtil.server(this.ctx);
		Path path;
		try {
			path = Path.of(context.string("path").trim());
		} catch (InvalidPathException e) {
			throw new CommandException(ForensicsCommandUtil.error("no_file", context.string("path")));
		}
		if (!Files.isRegularFile(path)) {
			throw new CommandException(ForensicsCommandUtil.error("no_file", path.toString()));
		}
		SessionData data;
		try {
			data = this.archive().importLegacy(server, path);
		} catch (IOException e) {
			throw new CommandException(ForensicsCommandUtil.error("io", e.getMessage()));
		}
		this.warnings(context, data);
		context.feedback(this.ctx.tr("file.imported", data.edits().size(), path.getFileName().toString()));
	}

	private void export(CommandContext context) throws CommandException {
		String server = ForensicsCommandUtil.server(this.ctx);
		int edits = this.archive().edits(server);
		if (edits == 0) {
			throw new CommandException(ForensicsCommandUtil.error("nothing_to_save"));
		}
		String name = context.has("name") ? context.string("name") : this.archive().defaultName(server);
		if (!this.files().validName(name)) {
			throw new CommandException(ForensicsCommandUtil.error("bad_name", name));
		}
		Path path;
		try {
			path = this.archive().export(server, name);
		} catch (IOException e) {
			throw new CommandException(ForensicsCommandUtil.error("io", e.getMessage()));
		}
		Style link = Style.EMPTY.withColor(Formatting.AQUA).withUnderlined(true)
			.withClickEvent(new ClickEvent(ClickAction.OPEN_FILE, path.toAbsolutePath().toString()))
			.withHoverEvent(HoverEvent.showText(this.ctx.tr("file.open")));
		context.feedback(this.ctx.tr("file.exported", edits, Text.literal(path.getFileName().toString(), link)));
	}
}
