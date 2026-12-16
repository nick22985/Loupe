package com.nick22985.forensics.core.commands;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.Lookups;
import com.nick22985.forensics.api.ServerClock;
import com.nick22985.forensics.api.ServerProfile;
import com.nick22985.forensics.api.ServerProfiles;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.Sources;
import com.nick22985.forensics.api.query.QueryDriver;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.forensics.api.util.EditTextUtil;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.api.util.TimeUtil;
import com.nick22985.forensics.core.ServerTime;
import com.nick22985.forensics.core.SourceSelector;
import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.config.Setting;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.CommandUtil;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class QueryCommands {
	private static final String ON = "on";
	private static final String OFF = "off";
	private static final int MAX_PAGE = 1000000;
	private final ModuleContext ctx;
	private final ServerTime time;
	private final SourceSelector selector;

	public QueryCommands(ModuleContext ctx, ServerTime time, SourceSelector selector) {
		this.ctx = ctx;
		this.time = time;
		this.selector = selector;
	}

	public void register() {
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("pre").executes(context -> this.prePost(context, true))
			.then(CommandNode.argument("count", ArgSpec.integer(1, 1000)).executes(context -> this.prePost(context, true))));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("post").executes(context -> this.prePost(context, false))
			.then(CommandNode.argument("count", ArgSpec.integer(1, 1000)).executes(context -> this.prePost(context, false))));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("trace").executes(this::trace));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("servertime").executes(this::serverTime));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("source").executes(this::showSource)
			.then(CommandNode.argument("id", ArgSpec.word().suggest(this::sourceIds)).executes(this::setSource)));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("cancel").executes(this::cancel));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("continue").executes(this::resume));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("page")
			.then(CommandNode.argument("number", ArgSpec.integer(1, MAX_PAGE)).executes(this::page)));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("autopage").executes(context -> this.autoPage(context, null))
			.then(CommandNode.literal(ON).executes(context -> this.autoPage(context, true)))
			.then(CommandNode.literal(OFF).executes(context -> this.autoPage(context, false))));
	}

	private void autoPage(CommandContext context, Boolean on) {
		Setting<Boolean> setting = this.ctx.services().get(ForensicsSettings.class).autoPage();
		setting.set(on == null ? !setting.get() : on);
		this.ctx.kernel().config().saveIfDirty();
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr("query.autopage", ForensicsCommandUtil.toggle(setting.get()))));
	}

	private void prePost(CommandContext context, boolean before) throws CommandException {
		Edit edit = ForensicsCommandUtil.selected(this.ctx);
		LogSource source = ForensicsCommandUtil.source(this.ctx);
		int count = context.has("count") ? context.integer("count") : this.ctx.services().get(ForensicsSettings.class).prePostCount();
		ServerClock clock = this.ctx.services().get(ServerClock.class);
		if (this.ctx.services().get(Lookups.class).around(edit, before, count, clock.zone()) == null) {
			throw new CommandException(ForensicsCommandUtil.error("unsupported", source.displayName()));
		}
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr(before ? "query.pre" : "query.post", count, edit.player())));
	}

	private void trace(CommandContext context) throws CommandException {
		Edit edit = ForensicsCommandUtil.selected(this.ctx);
		LogSource source = ForensicsCommandUtil.source(this.ctx);
		if (!edit.action().item()) {
			throw new CommandException(ForensicsCommandUtil.error("trace_item"));
		}
		Duration slack = TimeUtil.slack(edit.time(), Instant.now());
		List<String> commands = this.ctx.services().get(Lookups.class).trace(List.of(edit), slack);
		if (commands == null) {
			throw new CommandException(ForensicsCommandUtil.error("unsupported", source.displayName()));
		}
		Session session = this.ctx.services().get(Selection.class).session();
		if (session != null) {
			session.filter().trace(List.of(edit), slack);
		}
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr("query.trace", EditTextUtil.block(edit))));
	}

	private void serverTime(CommandContext context) throws CommandException {
		LogSource source = ForensicsCommandUtil.source(this.ctx);
		ServerClock clock = this.ctx.services().get(ServerClock.class);
		if (!clock.automatic()) {
			context.feedback(this.ctx.tr("servertime.configured", clock.zone().getId(), TimeUtil.fullTime(Instant.now(), clock.zone())));
			return;
		}
		if (clock.probing()) {
			context.feedback(ForensicsCommandUtil.info(this.ctx.tr("servertime.busy")));
			return;
		}
		if (!this.time.probe(offset -> this.ctx.client().chat().message(offset == null
			? this.ctx.tr("servertime.failed")
			: this.ctx.tr("servertime.result", TimeUtil.utc(offset), TimeUtil.fullTime(Instant.now(), offset))))) {
			throw new CommandException(ForensicsCommandUtil.error("unsupported", source.displayName()));
		}
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr("servertime.probing")));
	}

	private void showSource(CommandContext context) throws CommandException {
		String server = ForensicsCommandUtil.server(this.ctx);
		Sources sources = this.ctx.services().get(Sources.class);
		ServerProfile profile = this.ctx.services().get(ServerProfiles.class).get(server);
		LogSource active = sources.active();
		Text current = active == null ? this.ctx.tr(this.selector.detecting() ? "source.detecting" : "source.none") : Text.literal(active.displayName());
		context.feedback(this.ctx.tr("source.current", current, profile.source()));
		List<String> ids = new ArrayList<>();
		for (LogSource source : sources.all()) {
			ids.add(source.id());
		}
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr("source.available", String.join(", ", ids))));
	}

	private void setSource(CommandContext context) throws CommandException {
		String server = ForensicsCommandUtil.server(this.ctx);
		String id = context.string("id");
		Sources sources = this.ctx.services().get(Sources.class);
		if (!ServerProfile.AUTO.equalsIgnoreCase(id) && sources.find(id) == null) {
			throw new CommandException(ForensicsCommandUtil.error("unknown_source", id));
		}
		ServerProfiles profiles = this.ctx.services().get(ServerProfiles.class);
		ServerProfile before = profiles.get(server);
		ServerProfile after = before.withSource(id);
		try {
			profiles.save(server, after);
		} catch (IOException e) {
			throw new CommandException(ForensicsCommandUtil.error("io", e.getMessage()));
		}
		if (before.equals(after)) {
			this.selector.select();
		}
		context.feedback(this.ctx.tr("source.set", id));
	}

	private void cancel(CommandContext context) {
		this.ctx.services().get(QueryDriver.class).cancel();
		context.feedback(this.ctx.tr("query.cancelled"));
	}

	private void resume(CommandContext context) throws CommandException {
		QueryDriver driver = this.ctx.services().get(QueryDriver.class);
		int page = driver.page() + 1;
		int pages = driver.pages();
		if (!this.ctx.services().get(Lookups.class).resume()) {
			throw new CommandException(ForensicsCommandUtil.error("nothing_to_continue"));
		}
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr("query.continued", page, pages)));
	}

	private void page(CommandContext context) throws CommandException {
		LogSource source = ForensicsCommandUtil.source(this.ctx);
		int page = context.integer("number");
		if (this.ctx.services().get(Lookups.class).page(page) == null) {
			throw new CommandException(ForensicsCommandUtil.error("unsupported", source.displayName()));
		}
		if (this.ctx.services().get(ForensicsSettings.class).driver().autoPage()) {
			context.feedback(ForensicsCommandUtil.paging(this.ctx, this.ctx.tr("query.page", page)));
		} else {
			context.feedback(ForensicsCommandUtil.info(this.ctx.tr("query.page.single", page)));
		}
	}

	private List<String> sourceIds(CommandContext context, String remaining) {
		List<String> out = new ArrayList<>();
		out.add(ServerProfile.AUTO);
		for (LogSource source : this.ctx.services().get(Sources.class).all()) {
			out.add(source.id());
		}
		return out;
	}
}
