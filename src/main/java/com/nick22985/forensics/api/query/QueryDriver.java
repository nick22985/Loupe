package com.nick22985.forensics.api.query;

import com.nick22985.forensics.api.source.EditFound;
import com.nick22985.forensics.api.source.PageInfo;
import com.nick22985.forensics.api.source.ParseResult;
import com.nick22985.forensics.api.source.QueryEnd;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class QueryDriver {
	private static final long NEVER = Long.MIN_VALUE / 2;
	private final LongSupplier clock;
	private final Consumer<String> sender;
	private final Supplier<DriverConfig> config;
	private final BooleanSupplier enabled;
	private final Deque<Query> queue = new ArrayDeque<>();
	private Query current;
	private Query last;
	private long lastSent = NEVER;
	private long stoppedAt = NEVER;
	private long lastActivity;
	private int pagesSent;
	private int nextPage = -1;
	private boolean results;
	private int page;
	private int pages;
	private int found;
	private boolean limited;
	private Query resumable;
	private int resumePage;
	private long revision;

	public QueryDriver(LongSupplier clock, Consumer<String> sender, Supplier<DriverConfig> config, BooleanSupplier enabled) {
		this.clock = clock;
		this.sender = sender;
		this.config = config;
		this.enabled = enabled;
	}

	public boolean submit(Query query) {
		if (!this.enabled.getAsBoolean()) {
			return false;
		}
		if (query.waits() && this.has(query.command())) {
			return false;
		}
		this.queue.addLast(query);
		this.revision++;
		return true;
	}

	public boolean has(String command) {
		if (this.current != null && this.current.command().equals(command)) {
			return true;
		}
		for (Query queued : this.queue) {
			if (queued.waits() && queued.command().equals(command)) {
				return true;
			}
		}
		return false;
	}

	public void tick() {
		if (!this.enabled.getAsBoolean()) {
			return;
		}
		long now = this.clock.getAsLong();
		DriverConfig config = this.config.get();
		if (this.current != null) {
			if (this.nextPage > 0 && !config.autoPage()) {
				this.hold(this.current, this.nextPage);
				this.nextPage = -1;
			}
			if (this.nextPage > 0 && now - this.lastSent >= config.minIntervalMs()) {
				this.sender.accept(this.current.pages().apply(this.nextPage));
				this.pagesSent++;
				this.nextPage = -1;
				this.results = false;
				this.lastSent = now;
				this.lastActivity = now;
				return;
			}
			long quiet = this.results ? config.quietMs() : config.timeoutMs();
			if (this.nextPage < 0 && now - this.lastActivity >= quiet) {
				this.finish(this.results || this.pagesSent > 1 ? QueryStatus.FINISHED : QueryStatus.TIMED_OUT);
			}
			return;
		}
		if (this.queue.isEmpty() || now - this.lastSent < config.minIntervalMs()) {
			return;
		}
		Query next = this.queue.pollFirst();
		this.sender.accept(next.command());
		this.lastSent = now;
		this.stoppedAt = Long.MIN_VALUE / 2;
		this.revision++;
		if (!next.waits()) {
			next.done().accept(QueryStatus.FINISHED);
			return;
		}
		this.current = next;
		this.last = next;
		this.lastActivity = now;
		this.pagesSent = 1;
		this.nextPage = -1;
		this.results = false;
		this.page = 0;
		this.pages = 0;
		this.found = 0;
		this.limited = false;
		this.resumable = null;
	}

	public void accept(List<ParseResult> parsed) {
		if (this.current == null || parsed.isEmpty()) {
			return;
		}
		Query query = this.current;
		this.lastActivity = this.clock.getAsLong();
		for (ParseResult result : parsed) {
			query.results().accept(result);
			if (result instanceof QueryEnd) {
				this.finish(QueryStatus.FINISHED);
				return;
			}
			this.results = true;
			if (result instanceof EditFound) {
				this.found++;
				this.revision++;
			}
			if (result instanceof PageInfo info) {
				this.page = info.page();
				this.pages = info.pages();
				this.revision++;
				DriverConfig config = this.config.get();
				if (info.page() < info.pages() && query.pages() != null) {
					if (config.autoPage() && this.pagesSent < config.maxPages()) {
						this.nextPage = info.page() + 1;
					} else {
						this.hold(query, info.page() + 1);
					}
				}
			}
		}
	}

	public void cancel() {
		this.queue.clear();
		this.limited = false;
		this.resumable = null;
		if (this.current != null) {
			this.finish(QueryStatus.CANCELLED);
		}
		this.stoppedAt = this.clock.getAsLong();
		this.revision++;
	}

	public void reset() {
		this.cancel();
		this.stoppedAt = NEVER;
	}

	public boolean stopped() {
		return this.current == null && this.queue.isEmpty() && this.clock.getAsLong() - this.stoppedAt < this.config.get().timeoutMs();
	}

	public boolean busy() {
		return this.current != null;
	}

	public Query current() {
		return this.current;
	}

	public Query last() {
		return this.last;
	}

	public int page() {
		return this.page;
	}

	public int pages() {
		return this.pages;
	}

	public int found() {
		return this.found;
	}

	public boolean limited() {
		return this.limited;
	}

	public boolean resume() {
		if (this.current != null || !this.queue.isEmpty() || this.resumable == null) {
			return false;
		}
		Query query = this.resumable;
		if (!this.submit(new Query(query.pages().apply(this.resumePage), query.pages(), query.results(), query.done(), query.waits()))) {
			return false;
		}
		this.limited = false;
		this.resumable = null;
		return true;
	}

	public int pending() {
		return this.queue.size() + (this.current != null ? 1 : 0);
	}

	public long revision() {
		return this.revision;
	}

	private void hold(Query query, int page) {
		this.limited = true;
		this.resumable = query;
		this.resumePage = page;
		this.revision++;
	}

	private void finish(QueryStatus status) {
		Query query = this.current;
		this.current = null;
		this.nextPage = -1;
		this.revision++;
		query.done().accept(status);
	}
}
