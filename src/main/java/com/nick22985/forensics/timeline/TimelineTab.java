package com.nick22985.forensics.timeline;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.forensics.api.TabHost;
import com.nick22985.forensics.api.util.EditTextUtil;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.api.util.TabUtil;
import com.nick22985.forensics.api.util.TimelineUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.CycleButton;
import com.nick22985.lib.ui.widget.Label;
import com.nick22985.lib.ui.widget.Row;
import com.nick22985.lib.ui.widget.RowList;
import com.nick22985.lib.ui.widget.Slider;
import com.nick22985.lib.util.DrawUtil;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TimelineTab implements ForensicsTab {
	private static final int ROW_HEIGHT = 12;
	private static final int WINDOW = 150;
	private static final int BUTTON_WIDTH = 24;
	private static final int TOGGLE_WIDTH = 60;
	private static final int SPEED_WIDTH = 80;
	private final ModuleContext ctx;
	private final TimelinePlayer player;
	private TabHost screen;
	private RowList list;
	private Slider slider;
	private int built = -1;

	public TimelineTab(ModuleContext ctx, TimelinePlayer player) {
		this.ctx = ctx;
		this.player = player;
	}

	@Override
	public String id() {
		return "timeline";
	}

	@Override
	public Text title() {
		return this.ctx.tr("tab.title");
	}

	@Override
	public long revision() {
		return this.player.revision() * 31 + this.player.position();
	}

	@Override
	public void build(TabHost screen, Rect area) {
		this.screen = screen;
		this.built = this.player.size();
		int x = area.x();
		int y = area.y();
		boolean active = this.player.active();
		Button toggle = screen.add(new Button(this.ctx.tr(active ? "tab.stop" : "tab.start"), () -> {
			if (this.player.active()) {
				this.player.stop();
			} else if (!this.player.start()) {
				screen.host().toast(this.ctx.services().get(ForensicsSettings.class).on() ? this.ctx.tr("error.empty") : ForensicsCommandUtil.error("off"), Text.literal(""));
			}
			screen.rebuild();
		}));
		toggle.bounds(x, y, TOGGLE_WIDTH, Theme.BUTTON_HEIGHT);
		x += TOGGLE_WIDTH + Theme.GAP;
		x = this.control(x, y, "⏮", "tab.first", () -> this.player.seek(0), active);
		x = this.control(x, y, "◀", "tab.back", () -> this.player.step(-1), active);
		Button play = this.add(x, y, Text.literal(this.player.playing() ? "⏸" : "▶"), this.ctx.tr("tab.play"), () -> {
			this.player.toggle();
			screen.rebuild();
		});
		play.labelColor(Theme.GREEN);
		x += BUTTON_WIDTH + Theme.GAP;
		x = this.control(x, y, "▶", "tab.step", () -> this.player.step(1), active);
		x = this.control(x, y, "⏭", "tab.last", () -> this.player.seek(this.player.size()), active);
		CycleButton<Double> speed = screen.add(new CycleButton<>(this.ctx.tr("tab.speed"), TimelinePlayer.SPEEDS, this.nearestSpeed(),
			value -> Text.literal(TimelineUtil.speedLabel(value)), this.player::speed));
		speed.bounds(x, y, SPEED_WIDTH, Theme.BUTTON_HEIGHT);
		x += SPEED_WIDTH + Theme.GAP;
		screen.add(new Label(() -> active ? new TimelineHud(this.ctx, this.player).title() : this.ctx.tr("tab.idle", this.player.preview().size())).color(Theme.LABEL))
			.bounds(x, y + 6, Math.max(0, area.right() - x), Theme.BUTTON_HEIGHT);
		y += Theme.BUTTON_HEIGHT + Theme.GAP;
		this.slider = screen.add(new Slider(0, Math.max(1, this.player.size()), this.player.position()).step(1)
			.label(value -> this.ctx.tr("tab.position", (int) value, this.player.size()))
			.onChange(value -> this.player.seek((int) value)));
		this.slider.bounds(area.x(), y, area.width(), Theme.BUTTON_HEIGHT);
		y += Theme.BUTTON_HEIGHT + Theme.GAP;
		this.list = screen.add(new RowList());
		this.list.bounds(area.x(), y, area.width(), area.bottom() - y);
		screen.footerNote(() -> this.ctx.tr("tab.hint"));
		this.refresh();
	}

	private int control(int x, int y, String icon, String tooltip, Runnable action, boolean active) {
		Button button = this.add(x, y, Text.literal(icon), this.ctx.tr(tooltip), action);
		if (!active) {
			button.labelColor(Theme.FAINT);
		}
		return x + BUTTON_WIDTH + Theme.GAP;
	}

	private Button add(int x, int y, Text label, Text tooltip, Runnable action) {
		Button button = this.screen.add(new Button(label, () -> {
			if (!this.player.active() && !this.player.start()) {
				return;
			}
			action.run();
		}));
		button.bounds(x, y, BUTTON_WIDTH, Theme.BUTTON_HEIGHT);
		button.tooltip(tooltip);
		return button;
	}

	private double nearestSpeed() {
		double speed = this.player.speed();
		double best = TimelinePlayer.SPEEDS.get(0);
		for (double candidate : TimelinePlayer.SPEEDS) {
			if (Math.abs(candidate - speed) < Math.abs(best - speed)) {
				best = candidate;
			}
		}
		return best;
	}

	@Override
	public void refresh() {
		if (this.built != this.player.size()) {
			this.screen.rebuild();
			return;
		}
		if ((int) this.slider.value() != this.player.position()) {
			this.slider.value(this.player.position());
		}
		List<Edit> steps = this.player.active() ? this.player.steps() : this.player.preview();
		List<Row> rows = new ArrayList<>();
		if (steps.isEmpty()) {
			rows.add(TabUtil.textRow(this.ctx.tr("tab.empty"), Theme.FAINT));
		}
		int position = this.player.position();
		int from = Math.max(0, position - WINDOW / 2);
		int to = Math.min(steps.size(), from + WINDOW);
		from = Math.max(0, to - WINDOW);
		if (from > 0) {
			rows.add(TabUtil.textRow(this.ctx.tr("tab.more", from), Theme.FAINT));
		}
		ZoneId zone = ZoneId.systemDefault();
		Instant now = Instant.now();
		for (int i = from; i < to; i++) {
			rows.add(this.row(steps.get(i), i, i < position, i == position - 1, zone, now));
		}
		if (to < steps.size()) {
			rows.add(TabUtil.textRow(this.ctx.tr("tab.more", steps.size() - to), Theme.FAINT));
		}
		this.list.rows(rows);
	}

	private Row row(Edit edit, int index, boolean applied, boolean current, ZoneId zone, Instant now) {
		Row row = new Row(ROW_HEIGHT);
		String number = Integer.toString(index + 1);
		String when = EditTextUtil.when(edit, zone, now);
		String what = EditTextUtil.symbol(edit.action()) + (edit.action().item() ? " " : "") + EditTextUtil.block(edit);
		String where = EditTextUtil.coords(edit.pos());
		int colour = applied ? 0xFF000000 | EditTextUtil.colour(edit.action()) : Theme.FAINT;
		row.selected(current).onClick(input -> {
			if (this.player.active() || this.player.start()) {
				this.player.seek(index + 1);
			}
		});
		row.decorate((canvas, self) -> {
			int y = self.y() + 2;
			int x = self.x() + 4;
			x += DrawUtil.textClipped(canvas, number, x, y, 34, Theme.FAINT) + Theme.GAP;
			x = Math.max(x, self.x() + 40);
			x += DrawUtil.textClipped(canvas, when, x, y, 90, applied ? Theme.LABEL : Theme.FAINT) + Theme.GAP * 2;
			x += DrawUtil.textClipped(canvas, edit.player(), x, y, 90, applied ? Theme.TEXT : Theme.FAINT) + Theme.GAP * 2;
			x += DrawUtil.textClipped(canvas, what, x, y, 140, colour) + Theme.GAP * 2;
			DrawUtil.textClipped(canvas, where, x, y, Math.max(0, self.right() - x - 4), Theme.FAINT);
		});
		return row;
	}
}
