package com.nick22985.forensics.core;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.ServerClock;
import com.nick22985.forensics.api.Sources;
import com.nick22985.forensics.api.TimePrecision;
import com.nick22985.forensics.api.query.Query;
import com.nick22985.forensics.api.query.QueryDriver;
import com.nick22985.forensics.api.source.EditFound;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.forensics.api.util.TimeUtil;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ServerTime {
	private final Sources sources;
	private final ServerClock clock;
	private final QueryDriver driver;

	public ServerTime(Sources sources, ServerClock clock, QueryDriver driver) {
		this.sources = sources;
		this.clock = clock;
		this.driver = driver;
	}

	public boolean supported() {
		LogSource source = this.sources.active();
		return source != null && source.queries().probe() != null;
	}

	public boolean probe(Consumer<ZoneOffset> done) {
		if (!this.supported() || this.clock.probing()) {
			return false;
		}
		List<Edit> found = new ArrayList<>();
		this.clock.probing(true);
		this.driver.submit(Query.of(this.sources.active().queries().probe()).onResult(result -> {
			if (result instanceof EditFound edit && edit.edit().precision() != TimePrecision.RELATIVE) {
				found.add(edit.edit());
			}
		}).onDone(status -> this.finish(found, done)));
		return true;
	}

	private void finish(List<Edit> found, Consumer<ZoneOffset> done) {
		this.clock.probing(false);
		Edit newest = null;
		for (Edit edit : found) {
			if (newest == null || edit.time().isAfter(newest.time())) {
				newest = edit;
			}
		}
		ZoneOffset offset = newest == null ? null : TimeUtil.estimateOffset(LocalDateTime.ofInstant(newest.time(), ZoneOffset.UTC), Instant.now());
		if (offset != null) {
			this.clock.probed(offset);
		}
		done.accept(offset);
	}
}
