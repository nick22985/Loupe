package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.Undo;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.forensics.api.PlayerColours;
import com.nick22985.forensics.api.PlayerFilter;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.ServerClock;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.TabHost;
import com.nick22985.forensics.api.Teleporter;
import com.nick22985.forensics.api.util.EditTextUtil;
import com.nick22985.forensics.api.util.TimeUtil;
import com.nick22985.forensics.screens.util.ScreenUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Slider;
import com.nick22985.lib.ui.widget.TextField;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class EditsTab implements ForensicsTab {
	private static final int FILTER_WIDTH = 120;
	private static final double STEPS = 1000;
	private static final int SIDE_PANEL_MIN = 400;
	private final ModuleContext ctx;
	private TabHost screen;
	private Session session;
	private EditTable table;
	private Slider from;
	private Slider to;
	private EditPanel panel;
	private String query = "";
	private Instant first = Instant.EPOCH;
	private Instant last = Instant.EPOCH;
	private int shown;

	public EditsTab(ModuleContext ctx) {
		this.ctx = ctx;
	}

	@Override
	public String id() {
		return "edits";
	}

	@Override
	public Text title() {
		return this.ctx.tr("tab.edits");
	}

	@Override
	public String badge(Session session) {
		return Integer.toString(session.store().size());
	}

	@Override
	public long revision() {
		Session session = this.screen == null ? null : this.screen.session();
		long base = session == null ? 0 : session.revision();
		return base * 31 + this.ctx.services().get(Selection.class).revision() * 17 + this.ctx.services().get(PlayerColours.class).revision();
	}

	@Override
	public void build(TabHost screen, Rect area) {
		this.screen = screen;
		this.session = screen.session();
		TextField filter = screen.add(new TextField(this.query).placeholder(this.ctx.tr("edits.filter")).onChange(value -> {
			this.query = value;
			this.refresh();
		}));
		filter.bounds(area.x(), area.y(), FILTER_WIDTH, Theme.FIELD_HEIGHT);
		int sliderWidth = (area.width() - FILTER_WIDTH - Theme.GAP * 2) / 2;
		this.from = screen.add(new Slider(0, STEPS, 0).step(1).label(value -> this.label(value, true)).onChange(value -> this.window()));
		this.from.bounds(filter.right() + Theme.GAP, area.y(), sliderWidth, Theme.FIELD_HEIGHT);
		this.to = screen.add(new Slider(0, STEPS, STEPS).step(1).label(value -> this.label(value, false)).onChange(value -> this.window()));
		this.to.bounds(this.from.right() + Theme.GAP, area.y(), area.right() - this.from.right() - Theme.GAP, Theme.FIELD_HEIGHT);
		int top = area.y() + Theme.FIELD_HEIGHT + Theme.GAP;
		boolean side = area.width() >= SIDE_PANEL_MIN;
		int tableRight = side ? area.right() - EditPanel.WIDTH - Theme.GAP : area.right();
		int tableBottom = side ? area.bottom() : area.bottom() - Theme.BUTTON_HEIGHT - Theme.GAP;
		ServerClock clock = this.ctx.services().get(ServerClock.class);
		this.table = screen.add(new EditTable().zone(clock.zone()).colours(this.ctx.services().get(PlayerColours.class)::colour).heads(this.ctx.client().player()::skinTexture)
			.onSelect(edit -> this.ctx.services().get(Selection.class).select(this.session, edit)).onTeleport(this::teleport)
			.details(edit -> List.of(Text.literal(EditTextUtil.summary(edit, clock.zone(), Instant.now())), this.ctx.tr("edits.hint")))
			.empty(this.ctx.tr("edits.empty")));
		this.table.bounds(area.x(), top, tableRight - area.x(), tableBottom - top);
		this.panel = new EditPanel(this.ctx, this::delete);
		if (side) {
			this.panel.build(screen, this.session, new Rect(tableRight + Theme.GAP, top, EditPanel.WIDTH, area.bottom() - top), true);
		} else {
			this.panel.build(screen, this.session, new Rect(area.x(), tableBottom + Theme.GAP, area.width(), Theme.BUTTON_HEIGHT), false);
		}
		screen.footerNote(() -> this.ctx.tr("edits.count", this.shown, this.session.store().size()));
		this.refresh();
		Edit selected = this.selected();
		if (selected != null) {
			this.table.reveal(selected);
		}
	}

	@Override
	public void refresh() {
		List<Edit> store = this.session.store().edits();
		this.first = store.isEmpty() ? Instant.EPOCH : store.get(0).time();
		this.last = store.isEmpty() ? Instant.EPOCH : store.get(store.size() - 1).time();
		for (Edit edit : store) {
			if (edit.time().isBefore(this.first)) {
				this.first = edit.time();
			}
			if (edit.time().isAfter(this.last)) {
				this.last = edit.time();
			}
		}
		PlayerFilter filter = this.session.filter();
		this.from.value(filter.from() == null ? 0 : this.position(filter.from()));
		this.to.value(filter.to() == null ? STEPS : this.position(filter.to()));
		this.from.enabled(!store.isEmpty());
		this.to.enabled(!store.isEmpty());
		List<EditRow> rows = new ArrayList<>();
		List<Edit> visible = this.session.visible();
		for (int i = 0; i < visible.size(); i++) {
			if (ScreenUtil.matches(visible.get(i), this.query)) {
				rows.add(new EditRow(i + 1, visible.get(i)));
			}
		}
		this.shown = rows.size();
		Edit selected = this.selected();
		this.table.rows(rows).selected(selected);
		this.panel.refresh(selected);
	}

	private Edit selected() {
		Selection selection = this.ctx.services().get(Selection.class);
		return selection.session() == this.session && this.session.store().contains(selection.edit()) ? selection.edit() : null;
	}

	private void delete() {
		Edit edit = this.selected();
		if (edit == null) {
			return;
		}
		Selection selection = this.ctx.services().get(Selection.class);
		Edit next = this.session.store().next(edit);
		this.ctx.services().get(Undo.class).remove(this.session, edit, ForensicsCommandUtil.message("undo.remove_edit", edit.player()));
		if (next != null && !next.equals(edit)) {
			selection.select(this.session, next);
		} else {
			selection.clear();
		}
	}

	private void teleport(Edit edit) {
		this.ctx.services().get(Selection.class).select(this.session, edit);
		this.ctx.services().get(Teleporter.class).teleport(edit.pos(), edit.world());
		this.screen.close();
	}

	private Text label(double value, boolean start) {
		boolean open = start ? value <= 0 : value >= STEPS;
		if (open) {
			return this.ctx.tr(start ? "edits.from_any" : "edits.to_any");
		}
		String time = TimeUtil.shortTime(this.time(value), this.ctx.services().get(ServerClock.class).zone());
		return this.ctx.tr(start ? "edits.from" : "edits.to", time);
	}

	private void window() {
		double start = this.from.value();
		double end = this.to.value();
		PlayerFilter filter = this.session.filter();
		if (start <= 0 && end >= STEPS) {
			filter.clearWindow();
		} else {
			filter.window(start <= 0 ? null : this.time(start), end >= STEPS ? null : this.time(end));
		}
	}

	private Instant time(double value) {
		long span = this.last.toEpochMilli() - this.first.toEpochMilli();
		return Instant.ofEpochMilli(this.first.toEpochMilli() + Math.round(span * value / STEPS));
	}

	private double position(Instant time) {
		long span = this.last.toEpochMilli() - this.first.toEpochMilli();
		if (span <= 0) {
			return 0;
		}
		return Math.max(0, Math.min(STEPS, (time.toEpochMilli() - this.first.toEpochMilli()) * STEPS / span));
	}
}
