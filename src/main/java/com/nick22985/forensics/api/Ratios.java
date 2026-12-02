package com.nick22985.forensics.api;

import com.nick22985.forensics.api.query.Query;
import com.nick22985.forensics.api.query.QueryDriver;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.forensics.api.source.QueryTemplates;
import com.nick22985.forensics.api.source.SumRow;
import com.nick22985.forensics.api.util.OreUtil;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class Ratios {
	private final ForensicsSettings settings;
	private final OreIndex ores;
	private final QueryDriver driver;
	private final Sources sources;
	private final ServerClock clock;

	public Ratios(ForensicsSettings settings, OreIndex ores, QueryDriver driver, Sources sources, ServerClock clock) {
		this.settings = settings;
		this.ores = ores;
		this.driver = driver;
		this.sources = sources;
		this.clock = clock;
	}

	public boolean supported() {
		LogSource source = this.sources.active();
		return source != null && source.queries().supports(QueryTemplates.SUM);
	}

	public List<Deposit> mined(Session session, String player) {
		return OreUtil.mined(this.ores.deposits(session), player, this.settings.oreBlocks());
	}

	public List<RatioPeriod> periods(Session session, String player) {
		return OreUtil.periods(this.mined(session, player), Duration.ofMinutes(this.settings.gapMinutes()), this.settings.minDeposits());
	}

	public void query(String player, List<RatioPeriod> periods, Consumer<RatioResult> each, Consumer<RatioTally> done) {
		LogSource source = this.sources.active();
		if (source == null || periods.isEmpty()) {
			done.accept(RatioTally.EMPTY);
			return;
		}
		QueryTemplates queries = source.queries();
		List<String> blocks = new ArrayList<>(this.settings.hostBlocks());
		blocks.addAll(this.settings.oreBlocks());
		RatioTally[] total = {RatioTally.EMPTY};
		int[] remaining = {periods.size()};
		for (RatioPeriod period : periods) {
			List<SumRow> rows = new ArrayList<>();
			Query query = Query.of(queries.sum(player, period.from(), period.to(), blocks, this.clock.zone(), Instant.now()))
				.onResult(result -> {
					if (result instanceof SumRow row) {
						rows.add(row);
					}
				})
				.onDone(status -> {
					RatioTally tally = OreUtil.tally(rows, this.settings.hostBlocks(), this.settings.oreBlocks());
					total[0] = total[0].plus(tally);
					each.accept(new RatioResult(period, tally, status));
					remaining[0]--;
					if (remaining[0] == 0) {
						done.accept(total[0]);
					}
				});
			if (queries.supports(QueryTemplates.PAGE)) {
				query = query.paged(queries::page);
			}
			this.driver.submit(query);
		}
	}
}
