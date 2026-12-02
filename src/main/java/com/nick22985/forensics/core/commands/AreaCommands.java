package com.nick22985.forensics.core.commands;

import com.nick22985.forensics.api.Forensics;
import com.nick22985.forensics.api.QueryArea;
import com.nick22985.forensics.api.query.Query;
import com.nick22985.forensics.api.query.QueryDriver;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.forensics.api.source.QueryTemplates;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.api.util.TimeUtil;
import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.BlockPos;
import com.nick22985.lib.util.CommandUtil;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class AreaCommands {
	public static final String ANY = "-";
	private static final String DEFAULT_AGE = "3d";
	private static final int MAX_RADIUS = 1000;
	private final ModuleContext ctx;

	public AreaCommands(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public void register() {
		CommandUtil.contribute(this.ctx, Forensics.GROUP, CommandNode.literal("area")
			.then(CommandNode.literal("clear").executes(this::clear))
			.then(CommandNode.argument("radius", ArgSpec.integer(1, MAX_RADIUS)).executes(this::query)
				.then(CommandNode.argument("age", ArgSpec.word().suggest(() -> List.of("1h", "12h", "3d", "7d", "30d"))).executes(this::query)
					.then(CommandNode.argument("player", ArgSpec.word().suggest(this::players)).executes(this::query)
						.then(CommandNode.argument("blocks", ArgSpec.greedy()).executes(this::query))))));
	}

	private List<String> players(CommandContext context, String remaining) {
		List<String> players = new ArrayList<>();
		players.add(ANY);
		players.addAll(ForensicsCommandUtil.players(this.ctx));
		return players;
	}

	private void query(CommandContext context) throws CommandException {
		LogSource source = ForensicsCommandUtil.source(this.ctx);
		QueryTemplates queries = source.queries();
		if (!queries.supports(QueryTemplates.AREA)) {
			throw new CommandException(ForensicsCommandUtil.error("unsupported", source.displayName()));
		}
		int radius = context.integer("radius");
		String ageText = context.has("age") ? context.string("age") : DEFAULT_AGE;
		Duration age = TimeUtil.duration(ageText);
		if (age == null) {
			throw new CommandException(ForensicsCommandUtil.error("bad_time", ageText));
		}
		String player = context.has("player") && !ANY.equals(context.string("player")) ? context.string("player") : null;
		List<String> blocks = new ArrayList<>();
		if (context.has("blocks")) {
			for (String block : context.string("blocks").split("[\\s,]+")) {
				if (!block.isBlank()) {
					blocks.add(block);
				}
			}
		}
		String command = queries.area(radius, age, player, blocks);
		Query query = Query.of(command);
		if (queries.supports(QueryTemplates.PAGE)) {
			query = query.paged(queries::page);
		}
		this.ctx.services().get(QueryDriver.class).submit(query);
		BlockPos centre = this.ctx.client().player().position().block();
		this.ctx.services().get(QueryArea.class).set(centre, radius, this.ctx.client().world().dimension());
		context.feedback(ForensicsCommandUtil.info(this.ctx.tr("area.sent", radius, ageText, command)));
	}

	private void clear(CommandContext context) {
		this.ctx.services().get(QueryArea.class).clear();
		context.feedback(this.ctx.tr("area.cleared"));
	}
}
