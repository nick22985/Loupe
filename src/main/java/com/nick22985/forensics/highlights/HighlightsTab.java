package com.nick22985.forensics.highlights;

import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.forensics.api.TabHost;
import com.nick22985.forensics.api.util.TabUtil;
import com.nick22985.forensics.highlights.util.HighlightUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.Label;
import com.nick22985.lib.ui.widget.Row;
import com.nick22985.lib.ui.widget.RowList;
import com.nick22985.lib.ui.widget.TextField;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.ModalUtil;
import com.nick22985.lib.util.WidgetSizeUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class HighlightsTab implements ForensicsTab {
	private static final int ROW_HEIGHT = 14;
	private final ModuleContext ctx;
	private final HighlightSettings settings;
	private TabHost screen;
	private RowList list;
	private Button add;
	private Button enabled;
	private Button scope;
	private String draft = "";
	private String sample = "";

	public HighlightsTab(ModuleContext ctx, HighlightSettings settings) {
		this.ctx = ctx;
		this.settings = settings;
	}

	@Override
	public String id() {
		return "highlights";
	}

	@Override
	public Text title() {
		return this.ctx.tr("tab.highlights");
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
		return this.settings.revision();
	}

	@Override
	public void build(TabHost screen, Rect area) {
		this.screen = screen;
		Text addLabel = this.ctx.tr("highlights.add");
		int addWidth = WidgetSizeUtil.buttonWidth(screen.host(), addLabel);
		this.add = screen.add(new Button(addLabel, this::add));
		this.add.bounds(area.right() - addWidth, area.y(), addWidth, Theme.BUTTON_HEIGHT);
		TextField field = screen.add(new TextField(this.draft).placeholder(this.ctx.tr("highlights.draft")).validator(this::problem).onChange(value -> {
			this.draft = value;
			this.buttons();
		}).onSubmit(value -> this.add()));
		field.bounds(area.x(), area.y(), this.add.x() - Theme.GAP - area.x(), Theme.FIELD_HEIGHT);
		int y = area.y() + Theme.FIELD_HEIGHT + Theme.GAP;
		TextField sampleField = screen.add(new TextField(this.sample).placeholder(this.ctx.tr("highlights.sample")).onChange(value -> this.sample = value));
		sampleField.bounds(area.x(), y, area.width(), Theme.FIELD_HEIGHT);
		y += Theme.FIELD_HEIGHT + Theme.GAP;
		screen.add(new Label(this::preview).color(Theme.TEXT)).bounds(area.x() + 4, y + 2, area.width() - 8, Theme.ROW);
		y += Theme.ROW + Theme.GAP;
		this.list = screen.add(new RowList());
		this.list.bounds(area.x(), y, area.width(), area.bottom() - y);
		this.scope = screen.footer(this.scopeLabel(), this::cycleScope);
		this.enabled = screen.footer(this.enabledLabel(), () -> this.settings.enabled().set(!this.settings.enabled().get()));
		screen.footerNote(() -> this.ctx.tr("highlights.count", this.settings.rules().size(), this.settings.problems().size()));
		this.refresh();
	}

	@Override
	public void refresh() {
		List<String> lines = this.settings.lines();
		List<Row> rows = new ArrayList<>();
		for (int i = 0; i < lines.size(); i++) {
			rows.add(this.row(i, lines.get(i)));
		}
		if (rows.isEmpty()) {
			rows.add(TabUtil.textRow(this.ctx.tr("highlights.empty"), Theme.FAINT));
		}
		this.list.rows(rows);
		this.enabled.label(this.enabledLabel());
		this.scope.label(this.scopeLabel());
		this.buttons();
	}

	private Row row(int index, String line) {
		Row row = new Row(ROW_HEIGHT);
		int right = 2;
		right = TabUtil.rowButton(this.screen.host(), row, new Button(this.ctx.tr("highlights.delete"), () -> {
			this.settings.remove(index);
			this.ctx.kernel().config().save();
		}).labelColor(Theme.RED), right);
		int buttonsLeft = TabUtil.rowButton(this.screen.host(), row, new Button(this.ctx.tr("highlights.edit"), () -> ModalUtil.input(this.screen.screen(), this.ctx.tr("highlights.edit.title", index + 1),
			line, this::problem, value -> {
				this.settings.set(index, value.strip());
				this.ctx.kernel().config().save();
			})), right);
		Text shown;
		Text problem = this.problem(line);
		if (problem == null) {
			shown = this.parsed(line);
		} else {
			shown = Text.literal(line, Style.EMPTY.withColor(Formatting.RED));
			row.tooltip(() -> List.of(problem));
		}
		row.decorate((canvas, self) -> {
			int y = self.y() + 3;
			DrawUtil.text(canvas, "#" + (index + 1), self.x() + 4, y, Theme.GOLD);
			int textX = self.x() + 26;
			DrawUtil.textClipped(canvas, shown, textX, y, self.right() - buttonsLeft - textX - Theme.GAP, Theme.TEXT);
		});
		return row;
	}

	private Text parsed(String line) {
		try {
			return HighlightUtil.preview(HighlightRule.parse(line));
		} catch (HighlightException e) {
			return Text.literal(line);
		}
	}

	private Text problem(String value) {
		if (value.isBlank()) {
			return null;
		}
		try {
			HighlightRule.parse(value);
			return null;
		} catch (HighlightException e) {
			return Text.literal(e.getMessage());
		}
	}

	private Text preview() {
		if (this.sample.isBlank()) {
			return this.ctx.tr("highlights.preview_hint").withStyle(Style.EMPTY.withColor(Formatting.DARK_GRAY));
		}
		List<HighlightRule> rules = new ArrayList<>(this.settings.rules());
		if (!this.draft.isBlank() && this.problem(this.draft) == null) {
			try {
				rules.add(HighlightRule.parse(this.draft));
			} catch (HighlightException e) {
				return Text.literal(this.sample);
			}
		}
		return HighlightUtil.apply(Text.literal(this.sample), rules);
	}

	private Text enabledLabel() {
		return this.ctx.tr(this.settings.enabled().get() ? "highlights.on" : "highlights.off");
	}

	private Text scopeLabel() {
		return this.ctx.tr("highlights.scope." + this.settings.scope().get().name().toLowerCase(Locale.ROOT));
	}

	private void cycleScope() {
		HighlightScope[] scopes = HighlightScope.values();
		this.settings.scope().set(scopes[(this.settings.scope().get().ordinal() + 1) % scopes.length]);
	}

	private void buttons() {
		this.add.enabled(!this.draft.isBlank() && this.problem(this.draft) == null);
	}

	private void add() {
		if (this.draft.isBlank() || this.problem(this.draft) != null) {
			return;
		}
		this.settings.add(this.draft.strip());
		this.ctx.kernel().config().save();
		this.draft = "";
		this.screen.rebuild();
	}
}
