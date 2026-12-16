package com.nick22985.packettools.connections;

import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.ConnectionEvent;
import com.nick22985.lib.platform.ConnectionStep;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.PanelScreen;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.LineList;
import com.nick22985.lib.ui.widget.TextArea;
import com.nick22985.lib.ui.widget.TextField;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.packettools.connections.util.ConnectionTextUtil;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/15/26 for NBT-Editor
 */
public final class ConnectionsScreen extends PanelScreen {
	private static final int LINE = 11;
	private static final int TIME_WIDTH = 66;
	private static final int ID_WIDTH = 26;
	private static final int STEP_WIDTH = 78;
	private static final int REFRESH_TICKS = 20;

	private final ModuleContext ctx;
	private final ConnectionWatch watch;
	private String filter = "";
	private List<ConnectionRow> rows = List.of();
	private ConnectionRow selected;
	private long seen = -1;
	private int ticks;
	private LineList list;
	private TextArea detail;
	private int headerY;

	public ConnectionsScreen(ModuleContext ctx, ConnectionWatch watch) {
		super(ctx.tr("title"));
		this.ctx = ctx;
		this.watch = watch;
	}

	@Override
	protected Text subtitle() {
		return this.ctx.tr("subtitle", this.watch.rows().size(), this.watch.connectionCount(), this.watch.warningCount());
	}

	@Override
	protected void buildPanel() {
		TextField search = new TextField(this.filter).placeholder(this.ctx.tr("filter")).onChange(value -> {
			this.filter = value;
			this.refresh();
		});
		this.add(search).bounds(this.bodyX, this.bodyY, this.bodyWidth, Theme.FIELD_HEIGHT);
		this.headerY = this.bodyY + Theme.FIELD_HEIGHT + Theme.GAP;
		int listY = this.headerY + LINE;
		int bottom = this.bodyY + this.bodyHeight;
		int listHeight = (bottom - listY) * 3 / 5;
		this.list = this.add(new LineList(LINE));
		this.list.bounds(this.bodyX, listY, this.bodyWidth, listHeight);
		this.list.follow(true).painter(this::paintRow).onSelect(index -> {
			this.selected = this.rows.get(index);
			this.showDetail();
		});
		int areaY = listY + listHeight + Theme.GAP;
		this.detail = this.add(new TextArea());
		this.detail.editable(false);
		this.detail.bounds(this.bodyX, areaY, this.bodyWidth, bottom - areaY);
		this.doneButton();
		this.footerButton(this.ctx.tr("copy"), this::copy);
		this.footerButton(this.ctx.tr("open_file"), this::openFile);
		this.footerButton(this.ctx.tr("clear"), () -> {
			this.watch.clear();
			this.selected = null;
			this.refresh();
			this.showDetail();
		});
		this.refresh();
		this.list.scrollToBottom();
		this.showDetail();
	}

	@Override
	protected void onTick() {
		this.ticks++;
		if (this.watch.version() != this.seen || this.ticks % REFRESH_TICKS == 0) {
			this.refresh();
		}
	}

	private void refresh() {
		this.seen = this.watch.version();
		String needle = this.filter.trim().toLowerCase(Locale.ROOT);
		List<ConnectionRow> rows = new ArrayList<>();
		int selectedIndex = -1;
		for (ConnectionRow row : this.watch.rows()) {
			if (needle.isEmpty() || this.searchText(row).contains(needle)) {
				if (row == this.selected) {
					selectedIndex = rows.size();
				}
				rows.add(row);
			}
		}
		this.rows = rows;
		if (this.selected != null && selectedIndex < 0) {
			this.selected = null;
			this.showDetail();
		}
		if (this.list != null) {
			this.list.count(rows.size());
			this.list.selected(selectedIndex);
		}
	}

	private String searchText(ConnectionRow row) {
		ConnectionEvent event = row.event();
		StringBuilder out = new StringBuilder("#").append(event.connection()).append(' ').append(this.plain(this.stepLabel(event.step())));
		out.append(' ').append(event.address()).append(' ').append(event.detail()).append(' ').append(row.origin()).append(' ').append(event.thread());
		if (row.warned()) {
			out.append(' ').append(this.plain(row.warning()));
		}
		return out.toString().toLowerCase(Locale.ROOT);
	}

	private void showDetail() {
		if (this.detail == null) {
			return;
		}
		if (this.selected == null) {
			this.detail.value("");
			this.detail.placeholder(this.ctx.tr("detail.none"));
			return;
		}
		this.detail.value(this.detailText(this.selected));
	}

	private String detailText(ConnectionRow row) {
		ConnectionEvent event = row.event();
		StringBuilder out = new StringBuilder();
		if (row.warned()) {
			out.append("!! ").append(this.plain(row.warning())).append("\n\n");
		}
		out.append(this.plain(this.ctx.tr("detail.time", ConnectionTextUtil.fullTime(event.time())))).append('\n');
		if (event.connection() != 0) {
			out.append(this.plain(this.ctx.tr("detail.connection", event.connection()))).append('\n');
		}
		out.append(this.plain(this.ctx.tr("detail.step", this.stepLabel(event.step())))).append('\n');
		if (event.address() != null) {
			out.append(this.plain(this.ctx.tr("detail.address", event.address()))).append('\n');
		}
		if (event.detail() != null) {
			out.append(this.plain(this.ctx.tr("detail.detail", event.detail()))).append('\n');
		}
		out.append(this.plain(this.ctx.tr("detail.thread", event.thread()))).append('\n');
		if (row.origin() != null) {
			out.append(this.plain(this.ctx.tr("detail.from", row.origin()))).append('\n');
		}
		if (!event.stack().isEmpty()) {
			out.append('\n').append(this.plain(this.ctx.tr("detail.stack"))).append('\n');
			for (String frame : event.stack()) {
				out.append("    at ").append(frame).append('\n');
			}
		}
		return out.toString().strip();
	}

	private void paintRow(Canvas canvas, int index, int x, int y, int width, boolean hovered) {
		ConnectionRow row = this.rows.get(index);
		ConnectionEvent event = row.event();
		int textY = y + 2;
		DrawUtil.text(canvas, ConnectionTextUtil.time(event.time()), x, textY, Theme.FAINT);
		DrawUtil.text(canvas, event.connection() == 0 ? "--" : "#" + event.connection(), x + TIME_WIDTH, textY, Theme.TEXT);
		int stepX = x + TIME_WIDTH + ID_WIDTH;
		DrawUtil.textClipped(canvas, this.stepLabel(event.step()), stepX, textY, STEP_WIDTH - Theme.GAP, row.warned() ? Theme.RED : this.stepColor(event.step()));
		int whereX = stepX + STEP_WIDTH;
		int fromWidth = this.fromWidth(width);
		DrawUtil.textClipped(canvas, Text.literal(this.where(event)), whereX, textY, x + width - fromWidth - Theme.GAP - whereX, row.warned() ? Theme.YELLOW : Theme.LABEL);
		if (row.origin() != null) {
			DrawUtil.textClipped(canvas, Text.literal(row.origin()), x + width - fromWidth, textY, fromWidth, Theme.LIGHT_PURPLE);
		}
	}

	private int fromWidth(int width) {
		return Math.max(80, (width - TIME_WIDTH - ID_WIDTH - STEP_WIDTH) * 3 / 5);
	}

	private String where(ConnectionEvent event) {
		String address = event.address() != null && event.step() != ConnectionStep.CLOSED ? event.address() : "";
		if (event.detail() == null) {
			return address;
		}
		return address.isEmpty() ? event.detail() : address + ": " + event.detail();
	}

	private int stepColor(ConnectionStep step) {
		return switch (step) {
			case JOIN -> Theme.GREEN;
			case LOGIN, LOGGED_IN -> Theme.AQUA;
			case STATUS -> Theme.FAINT;
			case DISCONNECT, ERROR -> Theme.RED;
			default -> Theme.TEXT;
		};
	}

	private Text stepLabel(ConnectionStep step) {
		return this.ctx.tr(ConnectionTextUtil.stepKey(step));
	}

	private String plain(Text text) {
		return this.ctx.client().chat().resolve(text).plain();
	}

	@Override
	protected void renderPanelBackground(Canvas canvas, int mouseX, int mouseY, float delta) {
		super.renderPanelBackground(canvas, mouseX, mouseY, delta);
		int x = this.bodyX + 4 + 2;
		int width = this.bodyWidth - 8 - Theme.SCROLLBAR_WIDTH - 1 - 4;
		int y = this.headerY + 1;
		DrawUtil.text(canvas, this.ctx.tr("column.time"), x, y, Theme.LABEL);
		DrawUtil.text(canvas, this.ctx.tr("column.connection"), x + TIME_WIDTH, y, Theme.LABEL);
		DrawUtil.text(canvas, this.ctx.tr("column.step"), x + TIME_WIDTH + ID_WIDTH, y, Theme.LABEL);
		DrawUtil.text(canvas, this.ctx.tr("column.address"), x + TIME_WIDTH + ID_WIDTH + STEP_WIDTH, y, Theme.LABEL);
		DrawUtil.text(canvas, this.ctx.tr("column.from"), x + width - this.fromWidth(width), y, Theme.LABEL);
		if (this.list != null && this.list.count() == 0) {
			DrawUtil.textCentered(canvas, this.ctx.tr("empty"), this.list.x() + this.list.width() / 2, this.list.y() + this.list.height() / 2 - 4, Theme.FAINT);
		}
	}

	private void copy() {
		StringBuilder out = new StringBuilder();
		if (this.selected != null) {
			out.append(this.detailText(this.selected));
		} else {
			for (ConnectionRow row : this.rows) {
				if (row.warned()) {
					out.append("!! ").append(this.plain(row.warning())).append(System.lineSeparator());
				}
				out.append(ConnectionTextUtil.fileLine(row.event(), row.origin()));
			}
		}
		this.ctx.client().system().setClipboard(out.toString().strip());
		this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr("copied"));
	}

	private void openFile() {
		if (!Files.isRegularFile(this.watch.file())) {
			this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr("list.none"));
			return;
		}
		this.ctx.client().system().openFile(this.watch.file());
	}
}
