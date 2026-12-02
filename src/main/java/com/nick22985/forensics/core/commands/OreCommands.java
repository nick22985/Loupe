package com.nick22985.forensics.core.commands;

import com.nick22985.forensics.api.Deposit;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.Insight;
import com.nick22985.forensics.api.OreIndex;
import com.nick22985.forensics.api.RatioPeriod;
import com.nick22985.forensics.api.RatioTally;
import com.nick22985.forensics.api.Ratios;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.query.QueryStatus;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.forensics.api.util.EditTextUtil;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.api.util.InsightUtil;
import com.nick22985.forensics.api.util.OreUtil;
import com.nick22985.forensics.api.util.TimeUtil;
import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.CommandUtil;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class OreCommands {
	private final ModuleContext ctx;

	public OreCommands(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public void register() {
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("ore").executes(this::list)
			.then(CommandNode.argument("page", ArgSpec.integer(1, Integer.MAX_VALUE)).executes(this::list)));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("ratio").executes(this::ratio)
			.then(CommandNode.argument("player", ArgSpec.word().suggest((context, remaining) -> ForensicsCommandUtil.players(this.ctx))).executes(this::ratio)));
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("insight").executes(this::insight)
			.then(CommandNode.argument("player", ArgSpec.word().suggest((context, remaining) -> ForensicsCommandUtil.players(this.ctx))).executes(this::insight)));
	}

	private void list(CommandContext context) throws CommandException {
		Session session = ForensicsCommandUtil.session(this.ctx);
		List<Deposit> deposits = new ArrayList<>();
		for (Deposit deposit : this.ctx.services().get(OreIndex.class).deposits(session)) {
			if (session.filter().test(deposit.firstEdit())) {
				deposits.add(deposit);
			}
		}
		if (deposits.isEmpty()) {
			context.feedback(this.ctx.tr("ore.none"));
			return;
		}
		int pages = (deposits.size() + ForensicsCommandUtil.PAGE_SIZE - 1) / ForensicsCommandUtil.PAGE_SIZE;
		int page = Math.min(context.has("page") ? context.integer("page") : 1, pages);
		context.feedback(ForensicsCommandUtil.heading(this.ctx.tr("ore.title", deposits.size(), page, pages)));
		ZoneId zone = ZoneId.systemDefault();
		Instant now = Instant.now();
		for (int i = (page - 1) * ForensicsCommandUtil.PAGE_SIZE; i < Math.min(deposits.size(), page * ForensicsCommandUtil.PAGE_SIZE); i++) {
			context.feedback(this.line(deposits.get(i), zone, now));
		}
		if (page < pages) {
			context.feedback(ForensicsCommandUtil.run("[" + this.ctx.tr("ore.next").plain() + "]", Forensics.ROOT + " ore " + (page + 1), this.ctx.tr("ore.next"), Formatting.AQUA));
		}
	}

	private Text line(Deposit deposit, ZoneId zone, Instant now) {
		Edit first = deposit.firstEdit();
		String pick = EditTextUtil.pickCommand(first);
		return Text.join(List.of(
			Text.literal(String.format(Locale.ROOT, "%3d ", deposit.number()), Style.EMPTY.withColor(Formatting.GOLD)),
			ForensicsCommandUtil.run(deposit.kind().id() + " x" + deposit.size(), pick, this.ctx.tr("chat.select"), Formatting.AQUA),
			Text.literal(" " + EditTextUtil.coords(first.pos()) + " " + EditTextUtil.when(first, zone, now) + " " + String.join(",", deposit.players()) + " ", Style.EMPTY.withColor(Formatting.GRAY)),
			ForensicsCommandUtil.run("[tp]", pick + " tp", this.ctx.tr("chat.teleport"), Formatting.DARK_AQUA)));
	}

	private void ratio(CommandContext context) throws CommandException {
		Session session = ForensicsCommandUtil.session(this.ctx);
		String player;
		if (context.has("player")) {
			player = context.string("player");
		} else {
			player = ForensicsCommandUtil.selected(this.ctx).player();
		}
		LogSource source = ForensicsCommandUtil.source(this.ctx);
		Ratios ratios = this.ctx.services().get(Ratios.class);
		if (!ratios.supported()) {
			throw new CommandException(ForensicsCommandUtil.error("unsupported", source.displayName()));
		}
		List<RatioPeriod> periods = ratios.periods(session, player);
		if (periods.isEmpty()) {
			ForensicsSettings settings = this.ctx.services().get(ForensicsSettings.class);
			throw new CommandException(ForensicsCommandUtil.error("no_periods", player, ratios.mined(session, player).size(), settings.minDeposits()));
		}
		context.feedback(ForensicsCommandUtil.heading(this.ctx.tr("ratio.title", player, periods.size())));
		ratios.query(player, periods, result -> this.ctx.client().chat().message(this.periodLine(result.period(), result.tally(), result.status())),
			total -> this.ctx.client().chat().message(ForensicsCommandUtil.heading(this.ctx.tr("ratio.summary", total.host(), total.ore(), OreUtil.ratio(total)))));
	}

	private void insight(CommandContext context) throws CommandException {
		Session session = ForensicsCommandUtil.session(this.ctx);
		String player = context.has("player") ? context.string("player") : ForensicsCommandUtil.selected(this.ctx).player();
		Duration gap = Duration.ofMinutes(this.ctx.services().get(ForensicsSettings.class).gapMinutes());
		Insight insight = InsightUtil.insight(player, session.store().player(player), this.ctx.services().get(OreIndex.class).deposits(session), gap);
		context.feedback(ForensicsCommandUtil.heading(this.ctx.tr("insight.title", player)));
		context.feedback(this.ctx.tr("insight.rate", insight.deposits(), InsightUtil.rate(insight.hours()), InsightUtil.rate(insight.depositsPerHour())));
		context.feedback(this.ctx.tr("insight.straightness", insight.tunnelBlocks(), InsightUtil.percent(insight.straightness())));
		Text beeline = this.ctx.tr("insight.beeline", InsightUtil.percent(insight.beeline()));
		if (insight.suspicious()) {
			beeline = Text.join(List.of(beeline, Text.literal(" "), this.ctx.tr("insight.suspicious").withStyle(Style.EMPTY.withColor(Formatting.RED))));
		}
		context.feedback(beeline);
	}

	private Text periodLine(RatioPeriod period, RatioTally tally, QueryStatus status) {
		ZoneId zone = ZoneId.systemDefault();
		long minutes = Math.max(1, Duration.between(period.from(), period.to()).toMinutes());
		Text line = this.ctx.tr("ratio.period", TimeUtil.shortTime(period.from(), zone), minutes, period.deposits().size(), tally.host(), tally.ore(), OreUtil.ratio(tally));
		if (status != QueryStatus.FINISHED) {
			line = Text.join(List.of(line, Text.literal(" "), this.ctx.tr("ratio.incomplete").withStyle(Style.EMPTY.withColor(Formatting.RED))));
		}
		return line;
	}
}
