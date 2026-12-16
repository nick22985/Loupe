package com.nick22985.forensics.core;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.ServerClock;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.Sources;
import com.nick22985.forensics.api.query.DriverConfig;
import com.nick22985.forensics.api.query.Query;
import com.nick22985.forensics.api.query.QueryDriver;
import com.nick22985.forensics.api.source.ChatLine;
import com.nick22985.forensics.api.source.EditFound;
import com.nick22985.forensics.api.source.LogParser;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.forensics.api.source.PageInfo;
import com.nick22985.forensics.api.source.ParseResult;
import com.nick22985.forensics.api.source.QueryHeader;
import com.nick22985.forensics.api.source.QueryTemplates;
import com.nick22985.forensics.api.source.TeleportEcho;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.lib.hook.ChatKind;
import com.nick22985.lib.hook.ChatReceiveEvent;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ChatIntake {
	public static final int PRIORITY = -100;
	private static final int HOLD_TICKS = 3;
	private static final Duration BATCH_GAP = Duration.ofSeconds(1);
	private final ModuleContext ctx;
	private final ForensicsSettings settings;
	private final Sessions sessions;
	private final Sources sources;
	private final ServerClock clock;
	private final QueryDriver driver;
	private final Selection selection;
	private final ChatRewriter rewriter;
	private Text held;
	private Edit heldEdit;
	private int heldTicks;
	private boolean echoing;
	private long batch;
	private Instant lastLogged;

	public ChatIntake(ModuleContext ctx, ChatRewriter rewriter) {
		this.ctx = ctx;
		this.settings = ctx.services().get(ForensicsSettings.class);
		this.sessions = ctx.services().get(Sessions.class);
		this.sources = ctx.services().get(Sources.class);
		this.clock = ctx.services().get(ServerClock.class);
		this.driver = ctx.services().get(QueryDriver.class);
		this.selection = ctx.services().get(Selection.class);
		this.rewriter = rewriter;
	}

	public void register() {
		this.ctx.hooks().on(CoreHooks.CHAT_RECEIVE, PRIORITY, this::receive);
		this.ctx.hooks().on(CoreHooks.CLIENT_TICK, event -> {
			if (this.held != null && ++this.heldTicks > HOLD_TICKS) {
				this.flush();
			}
		});
		this.settings.enabled().onChange(on -> {
			if (!on) {
				this.flush();
			}
		});
	}

	private void flush() {
		Text text = this.held;
		this.held = null;
		this.heldEdit = null;
		if (text != null) {
			this.echo(text);
		}
	}

	private void receive(ChatReceiveEvent event) {
		LogParser parser = this.sources.parser();
		String server = this.sessions.server();
		if (!this.settings.on() || this.echoing || parser == null || server == null || event.kind() == ChatKind.OVERLAY || event.overlay()) {
			return;
		}
		if (event.kind() == ChatKind.PLAYER && !this.settings.parsePlayerChat()) {
			return;
		}
		Instant now = Instant.now();
		List<ParseResult> results = parser.accept(ChatLine.of(event.original(), event.kind(), now));
		boolean probing = this.clock.probing();
		Text joined = this.release(parser, results);
		this.hold(parser, event, probing);
		if (results.isEmpty()) {
			return;
		}
		Edit shown = null;
		for (ParseResult result : results) {
			if (result instanceof EditFound found) {
				shown = found.edit();
				if (!probing) {
					Edit stored = this.log(server, found.edit(), now);
					if (stored != null) {
						shown = stored;
					}
				}
			} else if (result instanceof QueryHeader) {
				this.batch++;
			} else if (result instanceof TeleportEcho echo) {
				this.select(server, echo);
			} else if (result instanceof PageInfo page && !this.driver.busy()) {
				this.follow(page);
			}
		}
		this.driver.accept(results);
		if (shown != null && !probing) {
			this.rewriter.rewrite(event, shown, joined);
		} else if (joined != null) {
			this.echo(joined);
		}
	}

	private Edit log(String server, Edit edit, Instant now) {
		if (this.lastLogged != null && Duration.between(this.lastLogged, now).compareTo(BATCH_GAP) > 0) {
			this.batch++;
		}
		this.lastLogged = now;
		return this.sessions.sessionFor(server, edit.world()).store().merge(edit, this.batch, now);
	}

	private Text release(LogParser parser, List<ParseResult> results) {
		if (this.held == null) {
			return null;
		}
		boolean completed = results.stream().anyMatch(EditFound.class::isInstance);
		if (!completed && parser.waiting() == this.heldEdit) {
			return null;
		}
		Text text = this.held;
		this.held = null;
		this.heldEdit = null;
		if (completed) {
			return text;
		}
		this.echo(text);
		return null;
	}

	private void echo(Text text) {
		this.echoing = true;
		try {
			this.ctx.client().chat().message(text);
		} finally {
			this.echoing = false;
		}
	}

	private void hold(LogParser parser, ChatReceiveEvent event, boolean probing) {
		Edit waiting = parser.waiting();
		if (waiting == null || waiting == this.heldEdit || probing || !this.rewriter.active()) {
			return;
		}
		this.held = event.original();
		this.heldEdit = waiting;
		this.heldTicks = 0;
		event.cancel();
	}

	private void select(String server, TeleportEcho echo) {
		Session session = echo.world() == null ? this.sessions.active() : this.sessions.sessionFor(server, echo.world());
		if (session == null) {
			return;
		}
		List<Edit> edits = session.store().at(echo.pos());
		if (!edits.isEmpty()) {
			this.selection.select(session, edits.get(edits.size() - 1));
		}
	}

	private void follow(PageInfo page) {
		DriverConfig config = this.settings.driver();
		LogSource source = this.sources.active();
		if (source == null || !config.autoPage() || this.driver.stopped() || page.page() >= page.pages()) {
			return;
		}
		QueryTemplates queries = source.queries();
		if (queries.supports(QueryTemplates.PAGE) && this.driver.submit(Query.of(queries.page(page.page() + 1)).paged(queries::page))) {
			this.echo(ForensicsCommandUtil.paging(this.ctx, this.ctx.tr("paging.started", page.page() + 1, Math.min(page.pages(), page.page() + config.maxPages()))));
		}
	}
}
