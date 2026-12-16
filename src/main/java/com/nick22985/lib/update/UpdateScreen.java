package com.nick22985.lib.update;

import com.nick22985.lib.config.Setting;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.PanelScreen;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.Widget;
import com.nick22985.lib.ui.widget.Checkbox;
import com.nick22985.lib.ui.widget.Row;
import com.nick22985.lib.ui.widget.RowList;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.ReleaseUtil;
import com.nick22985.lib.util.SettingControlUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public final class UpdateScreen extends PanelScreen {
	private static final int LINE_HEIGHT = 10;
	private static final int HEADER_HEIGHT = 14;
	private static final int OPTION_HEIGHT = 18;
	private static final int INDENT = 4;

	private final UpdateChecker checker;
	private int revision;

	public UpdateScreen(UpdateChecker checker) {
		super(checker.tr("title"));
		this.checker = checker;
		this.revision = checker.revision();
	}

	@Override
	protected Text subtitle() {
		UpdatePlan plan = this.checker.plan();
		if (plan == null || this.checker.state() == UpdateState.CHECKING) {
			return this.checker.tr("installed", this.checker.current(), this.checker.gameVersion());
		}
		return this.checker.tr("subtitle", this.checker.current(), plan.release().version());
	}

	@Override
	protected void onTick() {
		if (this.revision != this.checker.revision()) {
			this.revision = this.checker.revision();
			this.rebuild();
		}
	}

	@Override
	public void onRemoved() {
		this.checker.save();
	}

	@Override
	protected void buildPanel() {
		RowList list = this.add(new RowList().gap(0));
		list.bounds(this.bodyX, this.bodyY, this.bodyWidth, this.bodyHeight);
		list.rows(this.rows(list.contentWidth() - INDENT * 2));
		UpdatePlan plan = this.checker.plan();
		switch (this.checker.state()) {
			case IDLE -> {
				if (plan == null) {
					this.footerButton(this.checker.tr("check_now"), () -> this.checker.check(false));
					this.doneButton();
					return;
				}
				if (plan.installable()) {
					this.footerButton(this.checker.tr("update"), this.checker::install);
				} else {
					this.footerButton(this.checker.tr("open_page"), () -> this.checker.openPage(plan));
				}
				this.footerButton(this.checker.tr("later"), this::close);
				if (!this.checker.skipped(plan)) {
					this.footerButton(this.checker.tr("skip"), () -> {
						this.checker.skip(plan);
						this.close();
					});
				}
			}
			case CHECKING -> {
				this.footerButton(this.checker.tr("check_now"), () -> {
				}).enabled(false);
				this.doneButton();
			}
			case DOWNLOADING -> {
				this.footerButton(this.checker.tr("update"), () -> {
				}).enabled(false);
				this.footerButton(this.checker.tr("later"), this::close);
			}
			case READY -> {
				this.footerButton(this.checker.tr("quit"), this.checker::quit);
				this.doneButton();
			}
			case FAILED -> {
				this.footerButton(this.checker.tr("retry"), this.checker::install);
				this.footerButton(this.checker.tr("open_page"), () -> this.checker.openPage(plan));
				this.footerButton(this.checker.tr("later"), this::close);
			}
		}
	}

	private List<Row> rows(int width) {
		List<Row> rows = new ArrayList<>();
		UpdatePlan plan = this.checker.plan();
		if (plan == null || this.checker.state() == UpdateState.CHECKING) {
			rows.add(this.header(this.checker.tr("status")));
			this.wrapped(rows, this.status(), width, this.statusColor());
		} else {
			this.release(rows, plan, width);
		}
		rows.add(this.header(this.checker.tr("options")));
		for (Setting<Boolean> setting : this.checker.options()) {
			rows.add(this.option(setting));
		}
		return rows;
	}

	private Text status() {
		if (this.checker.state() == UpdateState.CHECKING) {
			return this.checker.tr("checking");
		}
		if (this.checker.checkError() != null) {
			return this.checker.tr("check_failed", this.checker.checkError());
		}
		if (!this.checker.checked()) {
			return this.checker.tr(this.checker.enabled() ? "not_checked" : "off");
		}
		return this.checker.tr("up_to_date", this.checker.current());
	}

	private int statusColor() {
		if (this.checker.state() == UpdateState.CHECKING) {
			return Theme.LABEL;
		}
		if (this.checker.checkError() != null) {
			return Theme.RED;
		}
		return this.checker.checked() ? Theme.GREEN : Theme.FAINT;
	}

	private void release(List<Row> rows, UpdatePlan plan, int width) {
		rows.add(this.header(this.checker.tr("available", plan.release().name())));
		for (UpdateFile file : plan.files()) {
			String old = file.old().stream().map(path -> path.getFileName().toString()).collect(Collectors.joining(", "));
			this.wrapped(rows, this.checker.tr("file", old, file.target().getFileName().toString()), width, Theme.TEXT);
		}
		if (!plan.missing().isEmpty()) {
			this.wrapped(rows, this.checker.tr("missing", this.checker.gameVersion(), String.join(", ", plan.missing())), width, Theme.YELLOW);
		}
		if (!plan.installable()) {
			this.wrapped(rows, this.checker.tr("manual"), width, Theme.LABEL);
		}
		if (this.checker.skipped(plan)) {
			this.wrapped(rows, this.checker.tr("skipped"), width, Theme.FAINT);
		}
		rows.add(this.header(this.checker.tr("notes")));
		List<String> notes = ReleaseUtil.notes(plan.release().notes());
		if (notes.isEmpty()) {
			rows.add(this.line(this.checker.tr("no_notes"), Theme.FAINT));
		}
		for (String note : notes) {
			if (note.isEmpty()) {
				rows.add(new Row(LINE_HEIGHT / 2));
				continue;
			}
			this.wrapped(rows, Text.literal(note), width, Theme.LABEL);
		}
	}

	private void wrapped(List<Row> rows, Text text, int width, int color) {
		for (Text line : this.host().wrap(text, width)) {
			rows.add(this.line(line, color));
		}
	}

	private Row header(Text text) {
		Row row = new Row(HEADER_HEIGHT);
		row.decorate((canvas, self) -> DrawUtil.textClipped(canvas, text, self.x() + 2, self.y() + 4, self.width() - 4, Theme.GOLD));
		return row;
	}

	private Row line(Text text, int color) {
		Row row = new Row(LINE_HEIGHT);
		row.decorate((canvas, self) -> DrawUtil.textClipped(canvas, text, self.x() + INDENT, self.y() + 1, self.width() - INDENT * 2, color));
		return row;
	}

	private Row option(Setting<Boolean> setting) {
		Row row = new Row(OPTION_HEIGHT);
		row.decorate((canvas, self) -> DrawUtil.textClipped(canvas, setting.label(), self.x() + INDENT, self.y() + (OPTION_HEIGHT - 8) / 2, self.width() - INDENT * 3 - Checkbox.BOX, Theme.TEXT));
		Widget control = SettingControlUtil.control(setting);
		if (control instanceof Checkbox checkbox) {
			row.placeRight(checkbox, INDENT, (OPTION_HEIGHT - Checkbox.BOX) / 2, Checkbox.BOX, Checkbox.BOX);
		}
		return row;
	}

	@Override
	protected void renderPanelBackground(Canvas canvas, int mouseX, int mouseY, float delta) {
		UpdatePlan plan = this.checker.plan();
		Text status = switch (this.checker.state()) {
			case DOWNLOADING -> this.checker.tr("downloading", Math.min(this.checker.progress() + 1, plan.files().size()), plan.files().size());
			case READY -> this.checker.tr("ready");
			case FAILED -> this.checker.tr("failed", this.checker.downloadError());
			default -> null;
		};
		if (status != null) {
			int color = this.checker.state() == UpdateState.FAILED ? Theme.RED : this.checker.state() == UpdateState.READY ? Theme.GREEN : Theme.LABEL;
			DrawUtil.textClipped(canvas, status, Theme.PAD + 1, this.footerY + (Theme.BUTTON_HEIGHT - 8) / 2, this.footerLeftWidth(), color);
		}
	}
}
