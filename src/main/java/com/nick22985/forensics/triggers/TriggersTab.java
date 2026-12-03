package com.nick22985.forensics.triggers;

import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.forensics.api.TabHost;
import com.nick22985.forensics.api.util.TabUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.ButtonStyle;
import com.nick22985.lib.ui.widget.Label;
import com.nick22985.lib.ui.widget.Row;
import com.nick22985.lib.ui.widget.RowList;
import com.nick22985.lib.ui.widget.TextField;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.ModalUtil;
import com.nick22985.lib.util.WidgetSizeUtil;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TriggersTab implements ForensicsTab {
	private static final int ROW_HEIGHT = 14;
	private static final int STATE_WIDTH = 24;
	private final ModuleContext ctx;
	private final TriggerEngine engine;
	private TabHost screen;
	private RowList list;
	private Button add;
	private String draft = "";
	private String sample = "";
	private String status = "";

	public TriggersTab(ModuleContext ctx, TriggerEngine engine) {
		this.ctx = ctx;
		this.engine = engine;
	}

	@Override
	public String id() {
		return "triggers";
	}

	@Override
	public Text title() {
		return this.ctx.tr("tab.triggers");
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
		return this.engine.revision();
	}

	@Override
	public void build(TabHost screen, Rect area) {
		this.screen = screen;
		Text addLabel = this.ctx.tr("triggers.add");
		int addWidth = WidgetSizeUtil.buttonWidth(screen.host(), addLabel);
		this.add = screen.add(new Button(addLabel, this::add));
		this.add.bounds(area.right() - addWidth, area.y(), addWidth, Theme.BUTTON_HEIGHT);
		TextField field = screen.add(new TextField(this.draft).placeholder(this.ctx.tr("triggers.draft")).validator(this::problem).onChange(value -> {
			this.draft = value;
			this.buttons();
		}).onSubmit(value -> this.add()));
		field.bounds(area.x(), area.y(), this.add.x() - Theme.GAP - area.x(), Theme.FIELD_HEIGHT);
		int y = area.y() + Theme.FIELD_HEIGHT + Theme.GAP;
		TextField sampleField = screen.add(new TextField(this.sample).placeholder(this.ctx.tr("triggers.sample")).onChange(value -> this.sample = value));
		sampleField.bounds(area.x(), y, area.width(), Theme.FIELD_HEIGHT);
		y += Theme.FIELD_HEIGHT + Theme.GAP;
		screen.add(new Label(this::preview).color(Theme.TEXT)).bounds(area.x() + 4, y + 2, area.width() - 8, Theme.ROW);
		y += Theme.ROW + Theme.GAP;
		this.list = screen.add(new RowList());
		this.list.bounds(area.x(), y, area.width(), area.bottom() - y);
		screen.footerNote(this::note);
		this.refresh();
	}

	@Override
	public void refresh() {
		List<String> lines = this.engine.settings().lines();
		List<Row> rows = new ArrayList<>();
		for (int i = 0; i < lines.size(); i++) {
			rows.add(this.row(i, lines.get(i)));
		}
		if (rows.isEmpty()) {
			rows.add(TabUtil.textRow(this.ctx.tr("triggers.empty"), Theme.FAINT));
		}
		this.list.rows(rows);
		this.buttons();
	}

	private Row row(int index, String line) {
		Row row = new Row(ROW_HEIGHT);
		TriggerSettings settings = this.engine.settings();
		int right = 2;
		right = TabUtil.rowButton(this.screen.host(), row, new Button(this.ctx.tr("triggers.delete"), () -> {
			settings.remove(index);
			this.ctx.kernel().config().save();
		}).labelColor(Theme.RED), right);
		right = TabUtil.rowButton(this.screen.host(), row, new Button(this.ctx.tr("triggers.edit"), () -> ModalUtil.input(this.screen.screen(), this.ctx.tr("triggers.edit.title", index + 1),
			line, this::problem, value -> {
				settings.set(index, value.strip());
				this.ctx.kernel().config().save();
			})), right);
		TriggerRule rule = this.parse(line);
		if (rule == null) {
			Text problem = this.problem(line);
			row.tooltip(() -> List.of(problem == null ? Text.EMPTY : problem));
			int buttonsLeft = right;
			row.decorate((canvas, self) -> DrawUtil.textClipped(canvas, Text.literal(line), self.x() + 4, self.y() + 3, self.width() - buttonsLeft - 8, Theme.RED));
			return row;
		}
		String server = this.engine.server();
		if (server != null) {
			Boolean override = this.engine.override(server, rule.name());
			String state = override == null ? "inherit" : override ? "on" : "off";
			right = TabUtil.rowButton(this.screen.host(), row, new Button(this.ctx.tr("triggers.here." + state), () -> this.cycle(server, rule.name(), override))
				.labelColor(override == null ? Theme.FAINT : override ? Theme.GREEN : Theme.RED), right);
		}
		boolean active = this.engine.active(rule, server);
		row.place(new Button(this.ctx.tr(rule.enabled() ? "triggers.on" : "triggers.off"), () -> {
			settings.enable(rule.name(), !rule.enabled());
			this.ctx.kernel().config().save();
		}).style(ButtonStyle.FLAT).labelColor(rule.enabled() ? Theme.GREEN : Theme.RED), 2, 1, STATE_WIDTH, ROW_HEIGHT - 2);
		int buttonsLeft = right;
		String summary = rule.scope().name().toLowerCase(Locale.ROOT) + " · " + String.join(",", rule.servers()) + " · " + rule.cooldown() + "s · " + rule.action().format();
		Text shown = Text.join(List.of(Text.literal(rule.name() + "  ", Style.EMPTY.withColor(active ? Formatting.WHITE : Formatting.GRAY)), Text.literal(summary, Style.EMPTY.withColor(Formatting.DARK_GRAY))));
		row.decorate((canvas, self) -> {
			int textX = self.x() + STATE_WIDTH + 8;
			DrawUtil.textClipped(canvas, shown, textX, self.y() + 3, self.right() - buttonsLeft - textX - Theme.GAP, Theme.TEXT);
		});
		row.tooltip(() -> List.of(Text.literal(rule.name()), Text.literal(rule.pattern().pattern(), Style.EMPTY.withColor(Formatting.GRAY)), this.ctx.tr(active ? "triggers.active" : "triggers.inactive")));
		return row;
	}

	private void cycle(String server, String name, Boolean override) {
		Boolean next = override == null ? Boolean.TRUE : override ? Boolean.FALSE : null;
		try {
			this.engine.override(server, name, next);
			this.status = "";
		} catch (IOException e) {
			this.status = e.getMessage();
		}
	}

	private TriggerRule parse(String line) {
		try {
			return TriggerRule.parse(line);
		} catch (TriggerException e) {
			return null;
		}
	}

	private Text problem(String value) {
		if (value.isBlank()) {
			return null;
		}
		try {
			TriggerRule.parse(value);
			return null;
		} catch (TriggerException e) {
			return Text.literal(e.getMessage());
		}
	}

	private Text preview() {
		if (this.sample.isBlank()) {
			return this.ctx.tr("triggers.preview_hint").withStyle(Style.EMPTY.withColor(Formatting.DARK_GRAY));
		}
		List<TriggerMatch> matches = this.engine.matches(this.sample);
		if (matches.isEmpty()) {
			return this.ctx.tr("triggers.preview_none");
		}
		List<Text> parts = new ArrayList<>();
		for (TriggerMatch match : matches) {
			if (!parts.isEmpty()) {
				parts.add(Text.literal(", ", Style.EMPTY.withColor(Formatting.DARK_GRAY)));
			}
			parts.add(Text.literal(match.rule().name() + ": ", Style.EMPTY.withColor(Formatting.WHITE)));
			parts.add(Text.literal(match.rule().action().kind().name().toLowerCase(Locale.ROOT) + " " + match.argument(), Style.EMPTY.withColor(Formatting.AQUA)));
		}
		return Text.join(parts);
	}

	private Text note() {
		if (!this.status.isEmpty()) {
			return Text.literal(this.status, Style.EMPTY.withColor(Formatting.RED));
		}
		String server = this.engine.server();
		int active = 0;
		for (TriggerRule rule : this.engine.settings().rules()) {
			if (this.engine.active(rule, server)) {
				active++;
			}
		}
		return this.ctx.tr("triggers.count", this.engine.settings().rules().size(), active, this.engine.settings().problems().size());
	}

	private void buttons() {
		this.add.enabled(!this.draft.isBlank() && this.problem(this.draft) == null);
	}

	private void add() {
		if (this.draft.isBlank() || this.problem(this.draft) != null) {
			return;
		}
		this.engine.settings().add(this.draft.strip());
		this.ctx.kernel().config().save();
		this.draft = "";
		this.screen.rebuild();
	}
}
