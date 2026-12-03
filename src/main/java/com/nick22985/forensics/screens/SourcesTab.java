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
import com.nick22985.forensics.api.source.PackException;
import com.nick22985.forensics.api.source.ParseResult;
import com.nick22985.forensics.api.source.PatternPack;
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
import com.nick22985.lib.util.ModalUtil;
import com.nick22985.lib.util.WidgetSizeUtil;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
	private boolean editing;
	private String draft;
	private Button save;
	private TabHost screen;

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
	public String group() {
		return SETUP;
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
		this.screen = screen;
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
			this.draft = null;
			screen.rebuild();
		})).bounds(area.x(), area.y(), SOURCE_WIDTH, Theme.BUTTON_HEIGHT);
		Text modeLabel = this.ctx.tr(this.editing ? "sources.test" : "sources.edit");
		Button mode = screen.add(new Button(modeLabel, () -> {
			this.editing = !this.editing;
			screen.rebuild();
		}));
		mode.bounds(area.x() + SOURCE_WIDTH + Theme.GAP, area.y(), WidgetSizeUtil.buttonWidth(screen.host(), modeLabel), Theme.BUTTON_HEIGHT);
		mode.tooltip(this.ctx.tr(this.editing ? "sources.test.desc" : "sources.edit.desc"));
		int top = area.y() + Theme.BUTTON_HEIGHT + Theme.GAP;
		int half = (area.width() - Theme.GAP) / 2;
		this.results = screen.add(new RowList().gap(1));
		this.results.bounds(area.x() + half + Theme.GAP, top, area.width() - half - Theme.GAP, area.bottom() - top);
		if (this.editing) {
			this.buildEditor(screen, area, mode.right(), top, half);
		} else {
			this.buildTester(screen, area, mode.right(), top, half);
		}
		screen.footerNote(() -> this.ctx.tr(this.editing ? "sources.edit_note" : "sources.note", this.source.displayName(), this.server() == null ? "-" : this.server()));
		this.run();
	}

	private void buildTester(TabHost screen, Rect area, int x, int top, int half) {
		Text examplesLabel = this.ctx.tr("sources.examples");
		Button examples = screen.add(new Button(examplesLabel, this::examples));
		examples.bounds(x + Theme.GAP, area.y(), WidgetSizeUtil.buttonWidth(screen.host(), examplesLabel), Theme.BUTTON_HEIGHT);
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
		this.area = screen.add(new TextArea().lineNumbers(true).placeholder(this.ctx.tr("sources.placeholder")).value(this.input).onChange(value -> {
			this.input = value;
			this.run();
		}));
		this.area.bounds(area.x(), top, half, area.bottom() - top);
	}

	private void buildEditor(TabHost screen, Rect area, int x, int top, int half) {
		Sources sources = this.ctx.services().get(Sources.class);
		String server = this.server();
		if (this.draft == null) {
			try {
				this.draft = sources.packJson(this.source, server);
			} catch (IOException e) {
				this.draft = "";
			}
		}
		Text saveLabel = this.ctx.tr("sources.save");
		this.save = screen.add(new Button(saveLabel, this::save));
		this.save.bounds(x + Theme.GAP, area.y(), WidgetSizeUtil.buttonWidth(screen.host(), saveLabel), Theme.BUTTON_HEIGHT);
		this.save.tooltip(this.ctx.tr("sources.save.desc"));
		Text resetLabel = this.ctx.tr("sources.reset");
		Button reset = screen.add(new Button(resetLabel, this::reset));
		reset.bounds(this.save.right() + Theme.GAP, area.y(), WidgetSizeUtil.buttonWidth(screen.host(), resetLabel), Theme.BUTTON_HEIGHT);
		reset.tooltip(this.ctx.tr("sources.reset.desc"));
		reset.enabled(server != null && Files.isRegularFile(sources.serverOverride(this.source.id(), server)));
		Path file = sources.overrideFile(this.source.id(), server);
		Text origin = file == null ? this.ctx.tr("sources.origin.bundled") : Text.literal(file.getFileName().toString());
		screen.add(new Label(origin).color(Theme.FAINT))
			.bounds(reset.right() + Theme.GAP * 2, area.y() + 4, area.right() - reset.right() - Theme.GAP * 2, Theme.ROW);
		this.area = screen.add(new TextArea().lineNumbers(true).value(this.draft).onChange(value -> {
			this.draft = value;
			this.run();
		}));
		this.area.bounds(area.x(), top, half, area.bottom() - top);
	}

	private String server() {
		return this.ctx.services().get(Sessions.class).server();
	}

	private void save() {
		String server = this.server();
		if (server == null) {
			return;
		}
		try {
			this.ctx.services().get(Sources.class).saveOverride(this.source, server, this.draft);
			this.screen.host().toast(this.ctx.tr("sources.saved"), Text.literal(this.source.displayName()));
		} catch (IOException | PackException e) {
			ModalUtil.error(this.screen.screen(), this.ctx.tr("sources.save"), Text.literal(e.getMessage()));
		}
	}

	private void reset() {
		String server = this.server();
		if (server == null) {
			return;
		}
		ModalUtil.confirmDanger(this.screen.screen(), this.ctx.tr("sources.reset"), this.ctx.tr("sources.reset.confirm", this.source.displayName(), server), this.ctx.tr("sources.reset"), () -> {
			try {
				this.ctx.services().get(Sources.class).resetOverride(this.source, server);
				this.draft = null;
				this.screen.rebuild();
			} catch (IOException e) {
				ModalUtil.error(this.screen.screen(), this.ctx.tr("sources.reset"), Text.literal(e.getMessage()));
			}
		});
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
		if (this.editing) {
			this.check();
			return;
		}
		Sources sources = this.ctx.services().get(Sources.class);
		LogParser parser = sources.effective(this.source, this.server()).parser(sources.context());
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

	private void check() {
		List<Row> rows = new ArrayList<>();
		PatternPack pack;
		try {
			pack = PatternPack.fromJson(this.draft == null ? "" : this.draft);
		} catch (PackException e) {
			rows.add(TabUtil.textRow(this.ctx.tr("sources.invalid", e.getMessage()), Theme.RED));
			this.results.rows(rows);
			this.save.enabled(false);
			return;
		}
		boolean sameId = pack.id().equals(this.source.id());
		this.save.enabled(sameId && this.server() != null);
		if (!sameId) {
			rows.add(TabUtil.textRow(this.ctx.tr("sources.wrong_id", this.source.id()), Theme.RED));
		}
		List<PackExample> examples = pack.examples();
		List<String> failures = pack.check(examples);
		rows.add(TabUtil.textRow(this.ctx.tr("sources.valid", pack.rules().size(), examples.size() - failures.size(), examples.size()), failures.isEmpty() ? Theme.GREEN : Theme.GOLD));
		for (String failure : failures) {
			rows.add(TabUtil.textRow(Text.literal(failure), Theme.RED));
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
