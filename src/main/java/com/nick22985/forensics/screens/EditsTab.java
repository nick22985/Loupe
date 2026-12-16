package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.BlockId;
import com.nick22985.forensics.api.Undo;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.EditItem;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.forensics.api.PlayerColours;
import com.nick22985.forensics.api.PlayerFilter;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.ServerClock;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.TabHost;
import com.nick22985.forensics.api.Teleporter;
import com.nick22985.forensics.api.util.EditTextUtil;
import com.nick22985.forensics.api.util.ItemUtil;
import com.nick22985.forensics.api.util.LegendUtil;
import com.nick22985.forensics.api.util.TimeUtil;
import com.nick22985.forensics.screens.util.ScreenUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextColor;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.ModalPanel;
import com.nick22985.lib.ui.widget.MultiDropdown;
import com.nick22985.lib.ui.widget.SearchList;
import com.nick22985.lib.ui.widget.Slider;
import com.nick22985.lib.ui.widget.TextField;
import com.nick22985.lib.util.ModalUtil;
import com.nick22985.lib.util.TextResolveUtil;
import com.nick22985.lib.util.TextStyleUtil;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class EditsTab implements ForensicsTab {
	private static final int FILTER_WIDTH = 120;
	private static final int ACTIONS_WIDTH = 90;
	private static final int SUBJECT_WIDTH = 110;
	private static final int KEY_WIDTH = 20;
	private static final int KEY_PANEL_WIDTH = 420;
	private static final int LIST_WIDTH = 44;
	private static final int LIST_PANEL_WIDTH = 320;
	private static final int SLIDERS_MIN = 200;
	private static final double STEPS = 1000;
	private static final int SIDE_PANEL_MIN = 400;
	private final ModuleContext ctx;
	private final Set<Edit> marked = new LinkedHashSet<>();
	private Session markedSession;
	private Edit anchor;
	private int marks;
	private TabHost screen;
	private Session session;
	private EditTable table;
	private MultiDropdown<Action> actions;
	private Button subject;
	private Button ids;
	private Button list;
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
		return (base * 31 + this.ctx.services().get(Selection.class).revision() * 17 + this.ctx.services().get(PlayerColours.class).revision()) * 31 + this.marks;
	}

	@Override
	public void build(TabHost screen, Rect area) {
		this.screen = screen;
		this.session = screen.session();
		if (this.markedSession != this.session) {
			this.marked.clear();
			this.anchor = null;
			this.markedSession = this.session;
		}
		TextField filter = screen.add(new TextField(this.query).placeholder(this.ctx.tr("edits.filter")).onChange(value -> {
			this.query = value;
			this.refresh();
		}));
		int pickers = ACTIONS_WIDTH + SUBJECT_WIDTH + LIST_WIDTH + KEY_WIDTH * 2 + Theme.GAP * 4;
		boolean oneRow = area.width() >= FILTER_WIDTH + pickers + SLIDERS_MIN + Theme.GAP * 2;
		int rowTwo = area.y() + Theme.FIELD_HEIGHT + Theme.GAP;
		filter.bounds(area.x(), oneRow ? area.y() : rowTwo, FILTER_WIDTH, Theme.FIELD_HEIGHT);
		PlayerFilter only = this.session.filter();
		this.actions = screen.add(new MultiDropdown<>(List.of(Action.values()), List.copyOf(only.actions()), this::actionLabel, this::actionsSummary, chosen -> only.actions(chosen)));
		this.actions.tooltip(this.ctx.tr("edits.actions.desc"));
		this.actions.bounds(oneRow ? filter.right() + Theme.GAP : area.x(), area.y(), ACTIONS_WIDTH, Theme.FIELD_HEIGHT);
		this.subject = screen.add(new Button(this.subjectLabel(), this::pickSubject));
		this.subject.tooltip(this.ctx.tr("edits.subject.desc"));
		this.subject.bounds(this.actions.right() + Theme.GAP, area.y(), oneRow ? SUBJECT_WIDTH : area.width() - pickers + SUBJECT_WIDTH, Theme.FIELD_HEIGHT);
		this.list = screen.add(new Button(this.listLabel(), this::showList));
		this.list.tooltip(this.ctx.tr("edits.list.desc"));
		this.list.bounds(this.subject.right() + Theme.GAP, area.y(), LIST_WIDTH, Theme.FIELD_HEIGHT);
		this.ids = screen.add(new Button(this.ctx.tr("edits.ids"), () -> only.ids(!only.ids())));
		this.ids.tooltip(this.ctx.tr("edits.ids.desc"));
		this.ids.bounds(this.list.right() + Theme.GAP, area.y(), KEY_WIDTH, Theme.FIELD_HEIGHT);
		Button key = screen.add(new Button(this.ctx.tr("edits.key"), this::showKey));
		key.tooltip(this.ctx.tr("edits.key.desc"));
		key.bounds(this.ids.right() + Theme.GAP, area.y(), KEY_WIDTH, Theme.FIELD_HEIGHT);
		int sliderY = oneRow ? area.y() : rowTwo;
		int sliderLeft = oneRow ? key.right() + Theme.GAP : filter.right() + Theme.GAP;
		int sliderWidth = (area.right() - sliderLeft - Theme.GAP) / 2;
		this.from = screen.add(new Slider(0, STEPS, 0).step(1).label(value -> this.label(value, true)).onChange(value -> this.window()));
		this.from.bounds(sliderLeft, sliderY, sliderWidth, Theme.FIELD_HEIGHT);
		this.to = screen.add(new Slider(0, STEPS, STEPS).step(1).label(value -> this.label(value, false)).onChange(value -> this.window()));
		this.to.bounds(this.from.right() + Theme.GAP, sliderY, area.right() - this.from.right() - Theme.GAP, Theme.FIELD_HEIGHT);
		int top = sliderY + Theme.FIELD_HEIGHT + Theme.GAP;
		boolean side = area.width() >= SIDE_PANEL_MIN;
		int tableRight = side ? area.right() - EditPanel.WIDTH - Theme.GAP : area.right();
		int tableBottom = side ? area.bottom() : area.bottom() - Theme.BUTTON_HEIGHT - Theme.GAP;
		ServerClock clock = this.ctx.services().get(ServerClock.class);
		this.table = screen.add(new EditTable().zone(clock.zone()).colours(this.ctx.services().get(PlayerColours.class)::colour).heads(this.ctx.client().player()::skinTexture)
			.onSelect(this::select).onTeleport(this::teleport).marked(this.marked).onMark(this::mark).onRange(this::range).listed(edit -> this.session.filter().listed(edit))
			.details(edit -> this.details(edit, clock))
			.empty(this.ctx.tr("edits.empty")));
		this.table.bounds(area.x(), top, tableRight - area.x(), tableBottom - top);
		this.panel = new EditPanel(this.ctx, this::delete, this::marked);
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
		this.actions.choose(List.copyOf(filter.actions()));
		this.subject.label(this.subjectLabel());
		this.ids.selected(filter.ids());
		this.list.label(this.listLabel());
		this.list.selected(filter.listOnly());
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

	private Text actionLabel(Action action) {
		return Text.join(List.of(Text.literal(EditTextUtil.symbol(action) + " ", Style.EMPTY.withColor(TextColor.rgb(EditTextUtil.colour(action)))),
			this.ctx.tr("edits.action." + action.name().toLowerCase(Locale.ROOT))));
	}

	private String itemLabel(String wanted) {
		if (!wanted.startsWith(EditItem.ID_PREFIX) && !wanted.startsWith(EditItem.UUID_PREFIX)) {
			return wanted;
		}
		for (Edit edit : this.session.store().edits()) {
			if (edit.item() != null && edit.item().name() != null && edit.item().matches(wanted)) {
				return edit.item().name() + ItemUtil.tag(edit.item());
			}
		}
		return wanted;
	}

	private List<Text> details(Edit edit, ServerClock clock) {
		List<Text> lines = new ArrayList<>();
		lines.add(Text.literal(EditTextUtil.summary(edit, clock.zone(), Instant.now())));
		lines.add(this.ctx.tr("edits.kind", this.actionLabel(edit.action())).withStyle(Style.EMPTY.withColor(Formatting.GRAY)));
		lines.addAll(ItemUtil.lines(edit.item()));
		lines.add(this.ctx.tr("edits.hint"));
		return lines;
	}

	private Text actionsSummary(List<Action> chosen) {
		if (chosen.isEmpty()) {
			return this.ctx.tr("edits.actions");
		}
		Text first = this.actionLabel(chosen.get(0));
		return chosen.size() == 1 ? first : this.ctx.tr("edits.actions.more", first, chosen.size() - 1);
	}

	private Text subjectLabel() {
		PlayerFilter filter = this.session.filter();
		if (filter.listOnly()) {
			return this.ctx.tr("edits.subject.list", filter.list().size()).withStyle(Style.EMPTY.withColor(Formatting.GOLD));
		}
		if (filter.item() != null) {
			return Text.literal(this.itemLabel(filter.item()), Style.EMPTY.withColor(Formatting.AQUA));
		}
		if (filter.block() != null) {
			return Text.literal(ScreenUtil.title(BlockId.of(filter.block()).path()));
		}
		return this.ctx.tr("edits.subject.any");
	}

	private Text subjectName(EditSubject subject) {
		if (subject.any()) {
			return this.ctx.tr("edits.subject.any");
		}
		if (subject.item() != null) {
			return Text.literal(subject.item(), Style.EMPTY.withColor(Formatting.AQUA));
		}
		return Text.literal(ScreenUtil.title(BlockId.of(subject.block()).path()));
	}

	private String subjectDetail(EditSubject subject) {
		if (subject.item() != null) {
			return TextResolveUtil.resolve(this.ctx.tr("edits.subject.item", subject.count()), this.screen.host());
		}
		return TextResolveUtil.resolve(this.ctx.tr("edits.subject.count", subject.count()), this.screen.host());
	}

	private void select(Edit edit) {
		if (!this.marked.isEmpty()) {
			this.marked.clear();
			this.marks++;
		}
		this.anchor = edit;
		this.ctx.services().get(Selection.class).select(this.session, edit);
	}

	private void mark(Edit edit) {
		Edit selected = this.selected();
		if (this.marked.isEmpty() && selected != null && !selected.equals(edit)) {
			this.marked.add(selected);
		}
		if (!this.marked.remove(edit)) {
			this.marked.add(edit);
		}
		this.anchor = edit;
		this.marks++;
	}

	private void range(Edit edit) {
		List<EditRow> rows = this.table.rows();
		int start = this.index(rows, this.anchor == null ? this.selected() : this.anchor);
		int end = this.index(rows, edit);
		if (start < 0) {
			start = end;
		}
		for (int i = Math.min(start, end); i <= Math.max(start, end); i++) {
			this.marked.add(rows.get(i).edit());
		}
		this.anchor = edit;
		this.marks++;
	}

	private int index(List<EditRow> rows, Edit edit) {
		for (int i = 0; i < rows.size(); i++) {
			if (rows.get(i).edit().equals(edit)) {
				return i;
			}
		}
		return -1;
	}

	private List<Edit> marked() {
		List<Edit> marked = new ArrayList<>();
		for (Edit edit : this.marked) {
			if (this.session.store().contains(edit)) {
				marked.add(edit);
			}
		}
		return marked;
	}

	private void showKey() {
		ForensicsSettings settings = this.ctx.services().get(ForensicsSettings.class);
		List<Text> lines = LegendUtil.lines(settings.recolour() && !settings.recolours().isEmpty());
		List<Text> joined = new ArrayList<>();
		for (Text line : lines) {
			if (!joined.isEmpty()) {
				joined.add(Text.literal("\n"));
			}
			joined.add(line);
		}
		ModalPanel panel = new ModalPanel(LegendUtil.title(), KEY_PANEL_WIDTH).message(Text.join(joined));
		panel.defaultAction(panel.closingAction(Text.translatable("gui.done"), null));
		this.screen.screen().openOverlay(panel);
	}

	private Text listLabel() {
		int size = this.session.filter().list().size();
		return size == 0 ? this.ctx.tr("edits.list") : this.ctx.tr("edits.list.count", size);
	}

	private String entryLabel(Edit edit) {
		String name = edit.itemName() == null ? ScreenUtil.title(edit.block().path()) : edit.itemName();
		return name + ItemUtil.tag(edit.item());
	}

	private void showList() {
		PlayerFilter filter = this.session.filter();
		List<Edit> entries = filter.list();
		ModalPanel panel = new ModalPanel(this.ctx.tr("edits.list.title", entries.size()), LIST_PANEL_WIDTH);
		if (entries.isEmpty()) {
			panel.message(this.ctx.tr("edits.list.empty"));
		} else {
			String remove = TextResolveUtil.resolve(this.ctx.tr("edits.list.remove"), this.screen.host());
			SearchList<Edit> rows = new SearchList<>(entries, edit -> Text.literal(this.entryLabel(edit), Style.EMPTY.withColor(Formatting.GOLD)), edit -> remove, edit -> {
				panel.close();
				filter.remove(edit);
				this.showList();
			});
			panel.content(rows, Math.min(200, Theme.FIELD_HEIGHT + 4 + entries.size() * SearchList.ROW_HEIGHT + 8));
		}
		panel.action(this.ctx.tr("edits.list.pick"), () -> {
			panel.close();
			this.pickListItem();
		}).tooltip(this.ctx.tr("edits.list.pick.desc"));
		if (!entries.isEmpty()) {
			panel.closingAction(this.ctx.tr(filter.listOnly() ? "edits.list.show_all" : "edits.list.only"), () -> filter.listOnly(!filter.listOnly()));
			panel.closingAction(this.ctx.tr("edits.list.trace"), () -> this.panel.trace(List.copyOf(filter.list()))).tooltip(this.ctx.tr("edits.list.trace.desc"));
			panel.closingAction(TextStyleUtil.colored(this.ctx.tr("edits.list.clear"), Theme.RED), filter::clearList);
		}
		panel.defaultAction(panel.closingAction(Text.translatable("gui.done"), null));
		this.screen.screen().openOverlay(panel);
	}

	private void pickListItem() {
		PlayerFilter filter = this.session.filter();
		Map<String, Edit> found = new LinkedHashMap<>();
		Map<String, Integer> counts = new HashMap<>();
		for (Edit edit : this.session.store().edits()) {
			if (!edit.action().item() || filter.ids() && (edit.item() == null || !edit.item().identified()) || filter.listed(edit)) {
				continue;
			}
			String key = edit.block().id() + "|" + ItemUtil.key(edit.item());
			found.putIfAbsent(key, edit);
			counts.merge(key, 1, Integer::sum);
		}
		List<Edit> choices = new ArrayList<>(found.values());
		choices.sort(Comparator.comparing(this::entryLabel, String.CASE_INSENSITIVE_ORDER));
		ModalUtil.pick(this.screen.screen(), this.ctx.tr("edits.list.pick.title"), choices, edit -> Text.literal(this.entryLabel(edit)),
			edit -> TextResolveUtil.resolve(this.ctx.tr("edits.subject.count", counts.get(edit.block().id() + "|" + ItemUtil.key(edit.item()))), this.screen.host()), picked -> {
				filter.add(List.of(picked));
				this.showList();
			});
	}

	private void pickSubject() {
		PlayerFilter filter = this.session.filter();
		List<EditSubject> subjects = ScreenUtil.subjects(this.session.store().edits(), filter.actions());
		ModalUtil.pick(this.screen.screen(), this.ctx.tr("edits.subject.title"), subjects, this::subjectName, this::subjectDetail, picked -> {
			filter.item(picked.item());
			filter.block(picked.block());
		});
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
