package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.forensics.api.ServerProfiles;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.Sources;
import com.nick22985.forensics.api.TabHost;
import com.nick22985.forensics.api.source.ChatLine;
import com.nick22985.forensics.api.source.EditFound;
import com.nick22985.forensics.api.source.LogParser;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.forensics.api.source.PackExample;
import com.nick22985.forensics.api.source.ParseResult;
import com.nick22985.forensics.api.util.ParseResultUtil;
import com.nick22985.forensics.api.util.TabUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.Dropdown;
import com.nick22985.lib.ui.widget.Label;
import com.nick22985.lib.ui.widget.Row;
import com.nick22985.lib.ui.widget.RowList;
import com.nick22985.lib.ui.widget.TextArea;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.WidgetSizeUtil;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class SourcesTab implements ForensicsTab {
	private static final int SOURCE_WIDTH = 110;
	private static final int ROW_HEIGHT = 12;
	private static final int LINE_WIDTH = 22;
	private final ModuleContext ctx;
	private LogSource source;
	private String input = "";
	private TextArea area;
	private RowList results;
	private int lines;
	private int matched;

	public SourcesTab(ModuleContext ctx) {
		this.ctx = ctx;
	}

	@Override
	public String id() {
		return "sources";
	}

	@Override
	public Text title() {
		return this.ctx.tr("tab.sources");
	}

	@Override
	public boolean needsSession() {
		return false;
	}

	@Override
	public long revision() {
		return this.ctx.services().get(Sources.class).revision();
	}

	@Override
	public void build(TabHost screen, Rect area) {
		Sources sources = this.ctx.services().get(Sources.class);
		List<LogSource> all = sources.all();
		if (all.isEmpty()) {
			screen.add(new Label(this.ctx.tr("sources.none")).color(Theme.FAINT)).bounds(area.x() + Theme.GAP, area.y() + Theme.GAP, area.width(), Theme.ROW);
			return;
		}
		if (this.source == null || !all.contains(this.source)) {
			this.source = this.initial(sources);
		}
		screen.add(new Dropdown<>(all, this.source, candidate -> Text.literal(candidate.displayName()), candidate -> {
			this.source = candidate;
			this.run();
		})).bounds(area.x(), area.y(), SOURCE_WIDTH, Theme.BUTTON_HEIGHT);
		Text examplesLabel = this.ctx.tr("sources.examples");
		Button examples = screen.add(new Button(examplesLabel, this::examples));
		examples.bounds(area.x() + SOURCE_WIDTH + Theme.GAP, area.y(), WidgetSizeUtil.buttonWidth(screen.host(), examplesLabel), Theme.BUTTON_HEIGHT);
		examples.tooltip(this.ctx.tr("sources.examples.desc"));
		Text clearLabel = this.ctx.tr("sources.clear");
		Button clear = screen.add(new Button(clearLabel, () -> {
			this.area.value("");
			this.input = "";
			this.run();
		}));
		clear.bounds(examples.right() + Theme.GAP, area.y(), WidgetSizeUtil.buttonWidth(screen.host(), clearLabel), Theme.BUTTON_HEIGHT);
		screen.add(new Label(() -> this.ctx.tr("sources.status", this.matched, this.lines)).color(Theme.FAINT))
			.bounds(clear.right() + Theme.GAP * 2, area.y() + 4, area.right() - clear.right() - Theme.GAP * 2, Theme.ROW);
		int top = area.y() + Theme.BUTTON_HEIGHT + Theme.GAP;
		int half = (area.width() - Theme.GAP) / 2;
		this.area = screen.add(new TextArea().lineNumbers(true).placeholder(this.ctx.tr("sources.placeholder")).value(this.input).onChange(value -> {
			this.input = value;
			this.run();
		}));
		this.area.bounds(area.x(), top, half, area.bottom() - top);
		this.results = screen.add(new RowList().gap(1));
		this.results.bounds(area.x() + half + Theme.GAP, top, area.width() - half - Theme.GAP, area.bottom() - top);
		screen.footerNote(() -> this.ctx.tr("sources.note", this.source.displayName()));
		this.run();
	}

	private LogSource initial(Sources sources) {
		String server = this.ctx.services().get(Sessions.class).server();
		if (server != null) {
			LogSource configured = sources.find(this.ctx.services().get(ServerProfiles.class).get(server).source());
			if (configured != null) {
				return configured;
			}
		}
		return sources.active() != null ? sources.active() : sources.all().get(0);
	}

	@Override
	public void refresh() {
		if (this.results != null) {
			this.run();
		}
	}

	private void examples() {
		List<String> lines = new ArrayList<>();
		for (PackExample example : this.source.pack().examples()) {
			lines.add(example.line());
		}
		this.input = String.join("\n", lines);
		this.area.value(this.input);
		this.run();
	}

	private void run() {
		LogParser parser = this.source.parser(this.ctx.services().get(Sources.class).context());
		Instant now = Instant.now();
		String[] lines = this.input.split("\n", -1);
		List<Row> rows = new ArrayList<>();
		this.lines = 0;
		this.matched = 0;
		Edit waiting = null;
		for (int i = 0; i < lines.length; i++) {
			String line = lines[i];
			if (line.isBlank()) {
				continue;
			}
			this.lines++;
			List<ParseResult> results = parser.accept(ChatLine.of(line, now.plusSeconds(i)));
			Edit pending = parser.waiting();
			if (results.isEmpty()) {
				boolean held = pending != null && !pending.equals(waiting);
				rows.add(this.row(i + 1, line, this.ctx.tr(held ? "sources.waiting" : "sources.no_match"), held ? Theme.GOLD : Theme.RED));
			} else {
				this.matched++;
				for (ParseResult result : results) {
					rows.add(this.row(i + 1, line, Text.literal(ParseResultUtil.describe(result)), result instanceof EditFound ? Theme.GREEN : Theme.AQUA));
				}
			}
			waiting = pending;
		}
		if (rows.isEmpty()) {
			rows.add(TabUtil.textRow(this.ctx.tr("sources.empty"), Theme.FAINT));
		}
		this.results.rows(rows);
	}

	private Row row(int number, String line, Text result, int colour) {
		Row row = new Row(ROW_HEIGHT);
		row.decorate((canvas, self) -> {
			String label = Integer.toString(number);
			DrawUtil.text(canvas, label, self.x() + LINE_WIDTH - 4 - canvas.textWidth(label), self.y() + 2, Theme.FAINT);
			DrawUtil.textClipped(canvas, result, self.x() + LINE_WIDTH, self.y() + 2, self.width() - LINE_WIDTH - 4, colour);
		});
		row.hoverable(true);
		row.tooltip(() -> List.of(Text.literal(line), result));
		return row;
	}
}
