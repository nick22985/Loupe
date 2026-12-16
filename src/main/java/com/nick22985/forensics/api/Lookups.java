package com.nick22985.forensics.api;

import com.nick22985.forensics.api.query.Query;
import com.nick22985.forensics.api.query.QueryDriver;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.forensics.api.source.LookupAction;
import com.nick22985.forensics.api.source.QueryTemplates;
import com.nick22985.lib.platform.BlockPos;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class Lookups {
	public static final int RECENT = 8;
	private final QueryDriver driver;
	private final Sources sources;
	private final QueryArea area;
	private final Supplier<BlockPos> position;
	private final Supplier<String> dimension;
	private final List<Lookup> recent = new ArrayList<>();
	private final Map<String, LookupPages> pages = new HashMap<>();
	private long revision;

	public Lookups(QueryDriver driver, Sources sources, QueryArea area, Supplier<BlockPos> position, Supplier<String> dimension) {
		this.driver = driver;
		this.sources = sources;
		this.area = area;
		this.position = position;
		this.dimension = dimension;
	}

	public QueryTemplates queries() {
		LogSource source = this.sources.active();
		return source == null ? null : source.queries();
	}

	public boolean supports(String template) {
		QueryTemplates queries = this.queries();
		return queries != null && queries.supports(template);
	}

	public String area(int radius, Duration since, String player, List<String> blocks) {
		if (!this.supports(QueryTemplates.AREA)) {
			return null;
		}
		return this.run(new Lookup(Lookup.AREA, this.queries().area(radius, since, player, blocks), radius, Instant.now()));
	}

	public List<String> area(int radius, Duration since, String player, List<String> blocks, List<String> actions) {
		if (!this.supports(QueryTemplates.AREA)) {
			return null;
		}
		List<String> commands = new ArrayList<>();
		for (String action : this.plan(actions)) {
			this.queue(commands, new Lookup(Lookup.AREA, this.queries().area(radius, since, player, blocks, action), radius, Instant.now()));
		}
		return commands;
	}

	public List<String> player(String player, Duration since, List<String> actions) {
		if (!this.supports(QueryTemplates.PLAYER)) {
			return null;
		}
		List<String> commands = new ArrayList<>();
		for (String action : this.plan(actions)) {
			this.queue(commands, new Lookup(Lookup.PLAYER, this.queries().player(player, since, action), 0, Instant.now()));
		}
		return commands;
	}

	public List<String> plan(List<String> actions) {
		List<LookupAction> known = this.actions();
		List<String> plan = new ArrayList<>();
		for (LookupAction action : known) {
			if (actions != null && actions.contains(action.id())) {
				if (action.argument().isBlank()) {
					return List.of(action.id());
				}
				plan.add(action.id());
			}
		}
		if (plan.isEmpty()) {
			plan.add(known.isEmpty() ? null : this.queries().fallback().id());
		}
		return plan;
	}

	public String player(String player, Duration since) {
		if (!this.supports(QueryTemplates.PLAYER)) {
			return null;
		}
		return this.run(new Lookup(Lookup.PLAYER, this.queries().player(player, since), 0, Instant.now()));
	}

	public List<LookupAction> actions() {
		QueryTemplates queries = this.queries();
		return queries == null ? List.of() : queries.actions();
	}

	public String around(Edit edit, boolean before, int count, ZoneId zone) {
		QueryTemplates queries = this.queries();
		if (queries == null) {
			return null;
		}
		String command = before ? queries.pre(edit.player(), edit.time(), count, zone, Instant.now()) : queries.post(edit.player(), edit.time(), count, zone, Instant.now());
		return command == null ? null : this.run(new Lookup(before ? Lookup.BEFORE : Lookup.AFTER, command, 0, Instant.now()));
	}

	public List<String> trace(List<Edit> edits, Duration margin) {
		if (!this.supports(QueryTemplates.TRACE)) {
			return null;
		}
		List<String> commands = new ArrayList<>();
		Set<String> items = new LinkedHashSet<>();
		Instant oldest = Instant.now();
		for (Edit edit : edits) {
			items.add(edit.block().id());
			if (edit.time().isBefore(oldest)) {
				oldest = edit.time();
			}
		}
		Duration since = Duration.between(oldest, Instant.now()).plus(margin);
		for (String command : this.queries().trace(List.copyOf(items), since)) {
			this.queue(commands, new Lookup(Lookup.TRACE, command, 0, Instant.now()));
		}
		return commands;
	}

	public String inspect() {
		if (!this.supports(QueryTemplates.INSPECT)) {
			return null;
		}
		String command = this.queries().inspect();
		this.driver.submit(Query.fire(command));
		return command;
	}

	public String page(int page) {
		if (!this.supports(QueryTemplates.PAGE)) {
			return null;
		}
		QueryTemplates queries = this.queries();
		String command = queries.page(page);
		this.driver.cancel();
		this.driver.submit(Query.of(command).paged(queries::page));
		return command;
	}

	public String rerun(Lookup lookup) {
		return this.run(new Lookup(lookup.kind(), lookup.command(), lookup.radius(), Instant.now()));
	}

	public void cancel() {
		this.driver.cancel();
	}

	public boolean resume() {
		return this.driver.resume();
	}

	public boolean hasMore(Lookup lookup) {
		LookupPages pages = this.pages.get(lookup.command());
		Query last = this.driver.last();
		return pages != null && pages.more() && last != null && last.results() == pages && this.driver.pending() == 0 && this.supports(QueryTemplates.PAGE);
	}

	public boolean more(Lookup lookup) {
		if (!this.hasMore(lookup)) {
			return false;
		}
		QueryTemplates queries = this.queries();
		LookupPages pages = this.pages.get(lookup.command());
		return this.driver.resume() || this.driver.submit(Query.of(queries.page(pages.page() + 1)).paged(queries::page).onResult(pages));
	}

	public List<Lookup> recent() {
		return List.copyOf(this.recent);
	}

	public long revision() {
		return this.revision * 31 + this.driver.revision();
	}

	private void queue(List<String> commands, Lookup lookup) {
		if (this.submit(lookup)) {
			commands.add(lookup.command());
		}
	}

	private String run(Lookup lookup) {
		this.submit(lookup);
		return lookup.command();
	}

	private boolean submit(Lookup lookup) {
		LookupPages pages = new LookupPages();
		Query query = Query.of(lookup.command()).onResult(pages);
		QueryTemplates queries = this.queries();
		if (queries != null && queries.supports(QueryTemplates.PAGE)) {
			query = query.paged(queries::page);
		}
		if (!this.driver.submit(query)) {
			return false;
		}
		if (lookup.radius() > 0) {
			this.area.set(this.position.get(), lookup.radius(), this.dimension.get());
		}
		this.recent.removeIf(previous -> previous.command().equals(lookup.command()));
		this.recent.add(0, lookup);
		while (this.recent.size() > RECENT) {
			this.pages.remove(this.recent.remove(this.recent.size() - 1).command());
		}
		this.pages.put(lookup.command(), pages);
		this.revision++;
		return true;
	}
}
