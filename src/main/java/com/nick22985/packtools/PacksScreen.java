package com.nick22985.packtools;

import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.ReloadReport;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.PanelScreen;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.LineList;
import com.nick22985.lib.ui.widget.MenuOption;
import com.nick22985.lib.ui.widget.PopoverMenu;
import com.nick22985.lib.ui.widget.Segmented;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.packtools.util.PackFormatUtil;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PacksScreen extends PanelScreen {
	private static final int LINE = 11;
	private static final int TIME_WIDTH = 52;
	private static final int COLUMNS = 5;
	private static final int INDENT = 10;
	private static final int VALUE_WIDTH = 64;

	private final ModuleContext ctx;
	private final ReloadHistory history;
	private final PackReportRows builder;
	private final PackAgentReport agent;
	private List<ReloadRecord> records = List.of();
	private List<ReportRow> rows = List.of();
	private long followed = -1;
	private long seen = -1;
	private boolean reloading;
	private int view = PackReportRows.SUMMARY;
	private LineList list;
	private LineList detail;
	private int columnsY;
	private int viewY;
	private int labelWidth;
	private int hoveredRow = -1;
	private int hoveredRecord = -1;

	public PacksScreen(ModuleContext ctx, ReloadHistory history) {
		super(ctx.tr("title"));
		this.ctx = ctx;
		this.history = history;
		this.builder = new PackReportRows(ctx);
		this.agent = new PackAgentReport(ctx, this.builder);
	}

	@Override
	protected Text subtitle() {
		if (this.ctx.client().packs().reloading()) {
			return this.ctx.tr("subtitle.reloading");
		}
		return this.builder.counted(this.history.scanning() ? "subtitle.scanning" : "subtitle", this.records.size());
	}

	@Override
	protected void buildPanel() {
		this.columnsY = this.bodyY;
		int listY = this.columnsY + LINE;
		int bottom = this.bodyY + this.bodyHeight;
		int listHeight = Math.max(LINE * 3, (bottom - listY) * 2 / 7);
		this.list = this.add(new LineList(LINE));
		this.list.bounds(this.bodyX, listY, this.bodyWidth, listHeight);
		this.list.tooltip(this::recordTooltip);
		this.list.painter(this::paintRecord).onSelect(index -> {
			this.followed = index == 0 ? -1 : this.records.get(index).report().started();
			this.showRows();
		});
		this.viewY = listY + listHeight + Theme.GAP;
		Segmented views = new Segmented(List.of(this.ctx.tr("view.summary"), this.ctx.tr("view.problems"), this.ctx.tr("view.stages"), this.ctx.tr("view.atlases"), this.ctx.tr("view.packs")), this.view,
			index -> {
				this.view = index;
				this.showRows();
				this.detail.scroll(0);
			});
		this.add(views).bounds(this.bodyX, this.viewY, views.preferredWidth(this.host()), Theme.BUTTON_HEIGHT);
		int detailY = this.viewY + Theme.BUTTON_HEIGHT + Theme.GAP;
		this.detail = this.add(new LineList(LINE));
		this.detail.bounds(this.bodyX, detailY, this.bodyWidth, bottom - detailY);
		this.detail.painter(this::paintRow);
		this.detail.tooltip(this::rowTooltip);
		this.doneButton();
		this.footerButton(this.ctx.tr("export"), () -> {
		}).onPress(button -> this.openMenu(button, this.ctx.tr("export.text"), () -> this.export(false), this.ctx.tr("export.agent"), () -> this.export(true)));
		this.footerButton(this.ctx.tr("copy"), () -> {
		}).onPress(button -> this.openMenu(button, this.ctx.tr("copy.text"), () -> this.copy(false), this.ctx.tr("copy.agent"), () -> this.copy(true)));
		this.footerButton(this.ctx.tr("reload"), () -> this.ctx.client().packs().reload());
		this.history.scanPending();
		this.refresh();
	}

	@Override
	protected void onTick() {
		boolean reloading = this.ctx.client().packs().reloading();
		this.history.scanPending();
		if (this.history.version() != this.seen || reloading != this.reloading) {
			this.reloading = reloading;
			this.refresh();
		}
	}

	private void refresh() {
		this.seen = this.history.version();
		this.records = this.history.records();
		if (this.list != null) {
			this.list.count(this.records.size());
			this.list.selected(this.records.isEmpty() ? -1 : this.selectedIndex());
		}
		this.showRows();
	}

	private int selectedIndex() {
		if (this.followed < 0) {
			return 0;
		}
		for (int i = 0; i < this.records.size(); i++) {
			if (this.records.get(i).report().started() == this.followed) {
				return i;
			}
		}
		this.followed = -1;
		return 0;
	}

	private ReloadRecord selected() {
		return this.records.isEmpty() ? null : this.records.get(this.selectedIndex());
	}

	private ReloadRecord previous() {
		int index = this.selectedIndex() + 1;
		return index < this.records.size() ? this.records.get(index) : null;
	}

	private void showRows() {
		ReloadRecord record = this.selected();
		this.rows = record == null ? List.of() : this.builder.rows(this.view, record, this.previous(), this.history.scanning());
		this.hoveredRow = -1;
		this.labelWidth = 0;
		for (ReportRow row : this.rows) {
			if (!row.heading() && !row.detail().isEmpty()) {
				this.labelWidth = Math.max(this.labelWidth, row.indent() * INDENT + this.host().textWidth(row.label()));
			}
		}
		if (this.detail != null) {
			this.detail.count(this.rows.size());
		}
	}

	private void paintRecord(Canvas canvas, int index, int x, int y, int width, boolean hovered) {
		ReloadRecord record = this.records.get(index);
		ReloadReport report = record.report();
		ReloadRecord previous = index + 1 < this.records.size() ? this.records.get(index + 1) : null;
		int textY = y + 2;
		int column = this.column(canvas, width);
		DrawUtil.text(canvas, PackFormatUtil.time(report.started()), x, textY, Theme.FAINT);
		int right = x + width;
		Text origin = this.builder.origin(report);
		int originWidth = right - COLUMNS * column - Theme.GAP - x - TIME_WIDTH;
		DrawUtil.textClipped(canvas, origin, x + TIME_WIDTH, textY, originWidth, report.place() == null ? Theme.FAINT : Theme.AQUA);
		if (hovered && canvas.textWidth(origin) > originWidth) {
			this.hoveredRecord = index;
		} else if (this.hoveredRecord == index) {
			this.hoveredRecord = -1;
		}
		DrawUtil.textRight(canvas, Text.literal(PackFormatUtil.bytes(record.atlasBytes())), right, textY, record.mipWarnings() > 0 ? Theme.GOLD : Theme.LABEL);
		right -= column;
		DrawUtil.textRight(canvas, Text.literal(PackFormatUtil.bytes(report.heapPeak())), right, textY, Theme.LABEL);
		right -= column;
		DrawUtil.textRight(canvas, Text.literal(PackFormatUtil.duration(report.longestFrameNanos())), right, textY, report.stalls() > 0 ? Theme.GOLD : Theme.LABEL);
		right -= column;
		if (previous != null) {
			long delta = report.nanos() - previous.report().nanos();
			int color = Math.abs(delta) * 20 > previous.report().nanos() ? delta > 0 ? Theme.RED : Theme.GREEN : Theme.FAINT;
			DrawUtil.textRight(canvas, Text.literal(PackFormatUtil.signedDuration(delta)), right, textY, color);
		}
		right -= column;
		DrawUtil.textRight(canvas, Text.literal(PackFormatUtil.duration(report.nanos())), right, textY, report.failed() ? Theme.RED : Theme.TEXT);
	}

	private void paintRow(Canvas canvas, int index, int x, int y, int width, boolean hovered) {
		ReportRow row = this.rows.get(index);
		int textY = y + 2;
		int left = x + row.indent() * INDENT;
		boolean clipped;
		if (row.heading()) {
			clipped = canvas.textWidth(row.label()) > width;
			DrawUtil.textClipped(canvas, row.label(), left, textY, width, row.labelColor());
		} else {
			int right = x + width;
			DrawUtil.textRight(canvas, row.change(), right, textY, row.changeColor());
			DrawUtil.textRight(canvas, row.value(), right - VALUE_WIDTH, textY, Theme.TEXT);
			int valueLeft = right - VALUE_WIDTH * 2 - Theme.GAP;
			if (row.detail().isEmpty()) {
				clipped = canvas.textWidth(row.label()) > valueLeft - left;
				DrawUtil.textClipped(canvas, row.label(), left, textY, valueLeft - left, row.labelColor());
			} else {
				int detailX = x + Math.min(this.labelWidth + Theme.GAP * 2, (valueLeft - x) / 2);
				clipped = canvas.textWidth(row.label()) > detailX - left - Theme.GAP || canvas.textWidth(row.detail()) > valueLeft - detailX;
				DrawUtil.textClipped(canvas, row.label(), left, textY, detailX - left - Theme.GAP, row.labelColor());
				DrawUtil.textClipped(canvas, row.detail(), detailX, textY, valueLeft - detailX, Theme.FAINT);
			}
		}
		if (hovered && clipped) {
			this.hoveredRow = index;
		} else if (this.hoveredRow == index) {
			this.hoveredRow = -1;
		}
	}

	private int column(Canvas canvas, int width) {
		int widest = 0;
		for (String key : List.of("column.total", "column.change", "column.frame", "column.heap", "column.atlases")) {
			widest = Math.max(widest, canvas.textWidth(this.ctx.tr(key)));
		}
		return Math.max(widest + Theme.GAP * 2, (width - TIME_WIDTH) / (COLUMNS + 2));
	}

	private List<Text> recordTooltip() {
		if (this.hoveredRecord < 0 || this.hoveredRecord >= this.records.size()) {
			return List.of();
		}
		return List.of(this.builder.origin(this.records.get(this.hoveredRecord).report()));
	}

	private List<Text> rowTooltip() {
		if (this.hoveredRow < 0 || this.hoveredRow >= this.rows.size()) {
			return List.of();
		}
		ReportRow row = this.rows.get(this.hoveredRow);
		return row.detail().isEmpty() ? List.of(row.label()) : List.of(row.label(), row.detail());
	}

	@Override
	protected void renderPanelBackground(Canvas canvas, int mouseX, int mouseY, float delta) {
		super.renderPanelBackground(canvas, mouseX, mouseY, delta);
		int x = this.bodyX + 4 + 2;
		int width = this.bodyWidth - 8 - Theme.SCROLLBAR_WIDTH - 1 - 4;
		int y = this.columnsY + 1;
		int column = this.column(canvas, width);
		int right = x + width;
		DrawUtil.text(canvas, this.ctx.tr("column.time"), x, y, Theme.LABEL);
		DrawUtil.text(canvas, this.ctx.tr("column.packs"), x + TIME_WIDTH, y, Theme.LABEL);
		DrawUtil.textRight(canvas, this.ctx.tr("column.atlases"), right, y, Theme.LABEL);
		right -= column;
		DrawUtil.textRight(canvas, this.ctx.tr("column.heap"), right, y, Theme.LABEL);
		right -= column;
		DrawUtil.textRight(canvas, this.ctx.tr("column.frame"), right, y, Theme.LABEL);
		right -= column;
		DrawUtil.textRight(canvas, this.ctx.tr("column.change"), right, y, Theme.LABEL);
		right -= column;
		DrawUtil.textRight(canvas, this.ctx.tr("column.total"), right, y, Theme.LABEL);
		if (this.list != null && this.list.count() == 0) {
			DrawUtil.textCentered(canvas, this.ctx.tr("empty"), this.list.x() + this.list.width() / 2, this.list.y() + this.list.height() / 2 - 4, Theme.FAINT);
		}
	}

	private void openMenu(Button anchor, Text text, Runnable onText, Text agent, Runnable onAgent) {
		boolean ready = this.selected() != null;
		List<MenuOption> options = List.of(MenuOption.of(text, onText).enabled(ready), MenuOption.of(agent, onAgent).enabled(ready).tooltip(this.ctx.tr("agent.tooltip")));
		this.openOverlay(new PopoverMenu(anchor.x(), anchor.y(), true, options));
	}

	private String report(boolean forAgent) {
		ReloadRecord record = this.selected();
		if (record == null) {
			return null;
		}
		if (forAgent) {
			return this.agent.build(this.records, this.selectedIndex());
		}
		StringBuilder out = new StringBuilder();
		for (ReportRow row : this.builder.all(record, this.previous())) {
			if (row.heading() && !out.isEmpty()) {
				out.append('\n');
			}
			out.append(row.plain(this.host())).append('\n');
		}
		return out.toString();
	}

	private void copy(boolean forAgent) {
		String report = this.report(forAgent);
		if (report == null) {
			return;
		}
		this.ctx.client().system().setClipboard(report.strip());
		this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr(forAgent ? "copied.agent" : "copied"));
	}

	private void export(boolean forAgent) {
		String report = this.report(forAgent);
		if (report == null) {
			return;
		}
		try {
			Path path = this.history.export(report, this.selected().report().started(), forAgent ? "md" : "txt");
			this.ctx.client().system().openFile(path);
			this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr("exported", path.getFileName().toString()));
		} catch (IOException e) {
			this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr("export.failed", String.valueOf(e.getMessage())));
		}
	}
}
