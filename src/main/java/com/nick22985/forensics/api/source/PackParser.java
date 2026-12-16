package com.nick22985.forensics.api.source;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.BlockId;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.EditItem;
import com.nick22985.forensics.api.TimePrecision;
import com.nick22985.forensics.api.util.ItemUtil;
import com.nick22985.forensics.api.util.SourceUtil;
import com.nick22985.forensics.api.util.TimeUtil;
import com.nick22985.lib.platform.BlockPos;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class PackParser implements LogParser {
	private static final Duration CONTEXT_TTL = Duration.ofSeconds(5);
	private final PatternPack pack;
	private final ParserContext context;
	private BlockPos contextPos;
	private String contextWorld;
	private Instant contextAt;
	private Edit pending;

	public PackParser(PatternPack pack, ParserContext context) {
		this.pack = pack;
		this.context = context;
	}

	@Override
	public List<ParseResult> accept(ChatLine line) {
		List<ParseResult> out = new ArrayList<>();
		String text = line.plain();
		if (text.isEmpty()) {
			return out;
		}
		if (this.contextAt != null && Duration.between(this.contextAt, line.received()).compareTo(CONTEXT_TTL) > 0) {
			this.clearContext();
		}
		Edit waiting = this.pending;
		for (PatternRule rule : this.pack.rules()) {
			Matcher matcher = rule.match(text);
			if (matcher == null) {
				continue;
			}
			switch (rule.kind()) {
				case EDIT -> this.edit(rule, matcher, line, out);
				case COORDS -> this.coords(rule, matcher, out);
				case HEADER -> this.header(rule, matcher, line, out);
				case PAGE -> this.page(rule, matcher, out);
				case SUM -> this.sum(rule, matcher, out);
				case TELEPORT -> out.add(new TeleportEcho(this.pos(rule, matcher), rule.group(matcher, "world"), rule.id()));
				case END -> {
					this.clearContext();
					this.pending = null;
					out.add(new QueryEnd(rule.id()));
				}
			}
		}
		if (waiting != null && this.pending == waiting) {
			this.pending = null;
		}
		return out;
	}

	@Override
	public void reset() {
		this.clearContext();
		this.pending = null;
	}

	@Override
	public Edit waiting() {
		return this.pending;
	}

	private void edit(PatternRule rule, Matcher matcher, ChatLine line, List<ParseResult> out) {
		String verb = rule.group(matcher, "verb");
		Action action = verb != null ? this.pack.verbs().get(verb.trim().toLowerCase(Locale.ROOT)) : rule.action();
		String player = rule.group(matcher, "player");
		if (action == null || player == null || player.isBlank()) {
			this.pending = null;
			return;
		}
		BlockId block = this.block(rule.group(matcher, "block"));
		String replaced = rule.group(matcher, "replaced");
		ParsedTime time = this.time(rule, matcher, line);
		String world = rule.group(matcher, "world");
		BlockPos pos = this.pos(rule, matcher);
		if (pos == null && this.contextPos != null) {
			pos = this.contextPos;
			this.contextAt = line.received();
		}
		if (world == null && this.contextWorld != null) {
			world = this.contextWorld;
			this.contextAt = line.received();
		}
		EditItem item = action.item() ? ItemUtil.find(line.text(), rule.group(matcher, "block"), block) : null;
		Edit edit = new Edit(time.instant(), time.precision(), player, action, block, replaced == null ? null : this.block(replaced), pos, world, this.pack.id(), this.extra(rule, matcher), item);
		if (pos == null) {
			this.pending = edit;
			return;
		}
		this.pending = null;
		out.add(new EditFound(this.finish(edit), rule.id()));
	}

	private void coords(PatternRule rule, Matcher matcher, List<ParseResult> out) {
		BlockPos pos = this.pos(rule, matcher);
		String world = rule.group(matcher, "world");
		if (this.pending != null) {
			Edit edit = this.pending.at(pos, world != null ? world : this.pending.world());
			this.pending = null;
			out.add(new EditFound(this.finish(edit), rule.id()));
			return;
		}
		out.add(new ContextCoords(pos, world, rule.id()));
	}

	private void header(PatternRule rule, Matcher matcher, ChatLine line, List<ParseResult> out) {
		BlockPos pos = this.pos(rule, matcher);
		String world = rule.group(matcher, "world");
		this.pending = null;
		this.contextPos = pos;
		this.contextWorld = world;
		this.contextAt = pos == null && world == null ? null : line.received();
		if (pos != null) {
			out.add(new ContextCoords(pos, world, rule.id()));
		}
		out.add(new QueryHeader(rule.id()));
	}

	private void page(PatternRule rule, Matcher matcher, List<ParseResult> out) {
		Integer page = SourceUtil.integer(rule.group(matcher, "page"));
		Integer pages = SourceUtil.integer(rule.group(matcher, "pages"));
		if (page != null && pages != null) {
			out.add(new PageInfo(page, pages, rule.id()));
		}
	}

	private void sum(PatternRule rule, Matcher matcher, List<ParseResult> out) {
		Integer created = SourceUtil.integer(rule.group(matcher, "created"));
		Integer destroyed = SourceUtil.integer(rule.group(matcher, "destroyed"));
		if (created != null && destroyed != null) {
			out.add(new SumRow(this.block(rule.group(matcher, "block")), created, destroyed, rule.id()));
		}
	}

	private String extra(PatternRule rule, Matcher matcher) {
		String extra = rule.group(matcher, "extra");
		String amount = rule.group(matcher, "amount");
		String detail = extra == null ? "" : extra.trim();
		if (amount == null) {
			return detail;
		}
		return detail.isEmpty() ? "x" + amount : "x" + amount + " " + detail;
	}

	private ParsedTime time(PatternRule rule, Matcher matcher, ChatLine line) {
		String text = rule.group(matcher, "time");
		if (text != null) {
			ParsedTime parsed = TimeUtil.absolute(text, this.pack.dateFormats(), this.context.zone().get(), line.received());
			if (parsed != null) {
				return parsed;
			}
		}
		Instant relative = TimeUtil.relative(rule.group(matcher, "age"), rule.group(matcher, "unit"), line.received());
		return new ParsedTime(relative != null ? relative : line.received(), TimePrecision.RELATIVE);
	}

	private BlockPos pos(PatternRule rule, Matcher matcher) {
		Integer x = SourceUtil.integer(rule.group(matcher, "x"));
		Integer y = SourceUtil.integer(rule.group(matcher, "y"));
		Integer z = SourceUtil.integer(rule.group(matcher, "z"));
		return x == null || y == null || z == null ? null : new BlockPos(x, y, z);
	}

	private BlockId block(String raw) {
		return this.context.blocks().apply(SourceUtil.blockName(raw));
	}

	private Edit finish(Edit edit) {
		if (edit.world() != null && !edit.world().isEmpty()) {
			return edit;
		}
		String world = this.context.world().get();
		return edit.at(edit.pos(), world == null ? "" : world);
	}

	private void clearContext() {
		this.contextPos = null;
		this.contextWorld = null;
		this.contextAt = null;
	}
}
