package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.forensics.api.Lookup;
import com.nick22985.forensics.api.Lookups;
import com.nick22985.forensics.api.OreIndex;
import com.nick22985.forensics.api.OreKind;
import com.nick22985.forensics.api.ServerProfiles;
import com.nick22985.forensics.api.ServerProfile;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.Sources;
import com.nick22985.forensics.api.TabHost;
import com.nick22985.forensics.api.query.Query;
import com.nick22985.forensics.api.query.QueryDriver;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.forensics.api.source.LookupAction;
import com.nick22985.forensics.api.source.QueryTemplates;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.api.util.TimeUtil;
import com.nick22985.lib.config.Setting;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.Checkbox;
import com.nick22985.lib.ui.widget.Dropdown;
import com.nick22985.lib.ui.widget.MultiDropdown;
import com.nick22985.lib.ui.widget.Row;
import com.nick22985.lib.ui.widget.RowList;
import com.nick22985.lib.ui.widget.ScrollPanel;
import com.nick22985.lib.ui.widget.Segmented;
import com.nick22985.lib.ui.widget.Slider;
import com.nick22985.lib.ui.widget.TextField;
import com.nick22985.lib.util.DrawUtil;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class LookupTab implements ForensicsTab {
	public static final List<String> AGES = List.of("1h", "12h", "1d", "3d", "7d", "30d");
	public static final List<String> VALUABLES = List.of("chest", "trapped_chest", "barrel", "ender_chest", "spawner", "beacon", "hopper", "furnace");
	private static final int CUSTOM = AGES.size();
	private static final int CUSTOM_WIDTH = 50;
	private static final int ALL = 0;
	private static final int ORES = 1;
	private static final int STORAGE = 2;
	private static final int ROW = 18;
	private static final int HEADER = 13;
	private static final int RADIUS_WIDTH = 84;
	private static final int PICK_WIDTH = 74;
	private static final int AGAIN_WIDTH = 46;
	private static final int ACTION_WIDTH = 150;
	private final ModuleContext ctx;
	private TabHost screen;
	private RowList list;
	private List<Row> form;
	private Button cancel;
	private Button resume;
	private Checkbox autoPage;
	private int age = 3;
	private String custom = "";
	private int radius = 30;
	private String player = "";
	private int blocks = ALL;
	private String name = "";
	private List<String> actions = new ArrayList<>();

	public LookupTab(ModuleContext ctx) {
		this.ctx = ctx;
	}

	@Override
	public String id() {
		return "lookup";
	}

	@Override
	public Text title() {
		return this.ctx.tr("tab.lookup");
	}

	@Override
	public boolean needsSession() {
		return false;
	}

	@Override
	public long revision() {
		Session session = this.ctx.services().get(Sessions.class).active();
		long base = session == null ? 0 : session.revision();
		return this.ctx.services().get(Lookups.class).revision() * 31 + base;
	}

	@Override
	public void build(TabHost screen, Rect area) {
		this.screen = screen;
		this.list = screen.add(new RowList());
		this.list.bounds(area.x(), area.y(), area.width(), area.height());
		this.form = this.form(area.width() - ScrollPanel.PADDING * 2 - Theme.SCROLLBAR_WIDTH - 2);
		this.resume = screen.footer(this.ctx.tr("lookup.continue"), () -> this.ctx.services().get(Lookups.class).resume());
		this.cancel = screen.footer(this.ctx.tr("lookup.cancel"), () -> this.ctx.services().get(Lookups.class).cancel());
		screen.footerNote(this::status);
		this.refresh();
	}

	@Override
	public void refresh() {
		List<Row> rows = new ArrayList<>(this.form);
		Session session = this.ctx.services().get(Sessions.class).active();
		if (session != null && session.store().size() > 0) {
			rows.add(this.header(this.ctx.tr("lookup.results")));
			rows.add(this.results(session));
		}
		List<Lookup> recent = this.ctx.services().get(Lookups.class).recent();
		if (!recent.isEmpty()) {
			rows.add(this.header(this.ctx.tr("lookup.recent")));
			for (Lookup lookup : recent) {
				rows.add(this.recent(lookup));
			}
		}
		this.list.rows(rows);
		QueryDriver driver = this.ctx.services().get(QueryDriver.class);
		this.cancel.enabled(driver.pending() > 0);
		this.resume.enabled(driver.pending() == 0 && driver.limited());
		this.autoPage.checked(this.ctx.services().get(ForensicsSettings.class).autoPage().get());
	}

	private List<Row> form(int width) {
		List<Row> rows = new ArrayList<>();
		rows.add(this.source());
		rows.add(this.paging());
		Row time = this.labelled(this.ctx.tr("lookup.since"));
		List<Text> ages = new ArrayList<>();
		for (String age : AGES) {
			ages.add(Text.literal(age));
		}
		ages.add(this.ctx.tr("lookup.since.custom"));
		Segmented segmented = new Segmented(ages, this.age, index -> this.age = index);
		int segmentedWidth = segmented.preferredWidth(this.screen.host());
		time.placeRight(segmented, 2, 1, segmentedWidth, Theme.BUTTON_HEIGHT);
		TextField customField = new TextField(this.custom).placeholder(this.ctx.tr("lookup.since.custom.hint")).maxLength(8)
				.validator(value -> value.isBlank() || TimeUtil.duration(value) != null ? null : this.ctx.tr("lookup.since.custom.bad"))
				.onChange(value -> {
					this.custom = value;
					if (!value.isBlank()) {
						this.age = CUSTOM;
						segmented.selected(CUSTOM);
					}
				});
		customField.tooltip(this.ctx.tr("lookup.since.custom.desc"));
		time.placeRight(customField, 2 + segmentedWidth + Theme.GAP, 1, CUSTOM_WIDTH, Theme.FIELD_HEIGHT);
		rows.add(time);
		List<LookupAction> actions = this.ctx.services().get(Lookups.class).actions();
		if (!actions.isEmpty()) {
			List<String> ids = new ArrayList<>();
			String everything = null;
			for (LookupAction each : actions) {
				ids.add(each.id());
				if (each.argument().isBlank()) {
					everything = each.id();
				}
			}
			this.actions.retainAll(ids);
			if (this.actions.isEmpty()) {
				this.actions.add(everything == null ? ids.get(0) : everything);
			}
			Row what = this.labelled(this.ctx.tr("lookup.action"));
			MultiDropdown<String> picker = new MultiDropdown<>(ids, this.actions, id -> Text.literal(this.label(actions, id)), chosen -> this.summary(actions, chosen),
					chosen -> this.actions = new ArrayList<>(chosen)).exclusive(everything);
			picker.tooltip(this.ctx.tr("lookup.action.desc"));
			what.placeRight(picker, 2, 1, Math.min(ACTION_WIDTH, width / 2), Theme.BUTTON_HEIGHT);
			rows.add(what);
		}

		rows.add(this.header(this.ctx.tr("lookup.area")));
		Row area = new Row(ROW);
		area.place(new Slider(5, 250, this.radius).step(5).label(value -> this.ctx.tr("lookup.radius", (int) value)).onChange(value -> this.radius = (int) value), 0, 1, RADIUS_WIDTH, Theme.BUTTON_HEIGHT);
		List<String> players = new ArrayList<>();
		players.add("");
		players.addAll(new TreeSet<>(ForensicsCommandUtil.players(this.ctx)));
		if (!players.contains(this.player)) {
			this.player = "";
		}
		area.place(new Dropdown<>(players, this.player, value -> value.isEmpty() ? this.ctx.tr("lookup.anyone") : Text.literal(value), value -> this.player = value), RADIUS_WIDTH + Theme.GAP, 1, PICK_WIDTH, Theme.BUTTON_HEIGHT);
		area.place(new Dropdown<>(List.of(ALL, ORES, STORAGE), this.blocks, value -> this.ctx.tr("lookup.blocks." + value), value -> this.blocks = value), RADIUS_WIDTH + PICK_WIDTH + Theme.GAP * 2, 1, PICK_WIDTH, Theme.BUTTON_HEIGHT);
		Button around = this.go(area, this::area);
		around.enabled(this.supports(QueryTemplates.AREA));
		around.tooltip(this.ctx.tr("lookup.area.desc"));
		rows.add(area);

		rows.add(this.header(this.ctx.tr("lookup.player")));
		Row one = new Row(ROW);
		Button byPlayer = this.go(one, this::player);
		TextField field = new TextField(this.name).placeholder(this.ctx.tr("lookup.player.name")).onChange(value -> {
			this.name = value;
			byPlayer.enabled(this.supports(QueryTemplates.PLAYER) && !value.isBlank());
		}).onSubmit(value -> byPlayer.press());
		one.place(field, 0, 1, Math.min(160, width - byPlayer.width() - Theme.GAP - 4), Theme.FIELD_HEIGHT);
		byPlayer.enabled(this.supports(QueryTemplates.PLAYER) && !this.name.isBlank());
		byPlayer.tooltip(this.ctx.tr("lookup.player.desc"));
		rows.add(one);

		rows.add(this.header(this.ctx.tr("lookup.inspect")));
		Row inspect = this.labelled(this.ctx.tr("lookup.inspect.desc"));
		Button toggle = new Button(this.ctx.tr("lookup.inspect.toggle"), this::inspect);
		toggle.enabled(this.supports(QueryTemplates.INSPECT));
		inspect.placeRight(toggle, 2, 1, this.screen.host().textWidth(toggle.label()) + 16, Theme.BUTTON_HEIGHT);
		rows.add(inspect);
		return rows;
	}

	private String label(List<LookupAction> actions, String id) {
		for (LookupAction each : actions) {
			if (each.id().equals(id)) {
				return each.label();
			}
		}
		return id;
	}

	private Text summary(List<LookupAction> actions, List<String> chosen) {
		if (chosen.isEmpty()) {
			return Text.EMPTY;
		}
		String first = this.label(actions, chosen.get(0));
		return chosen.size() == 1 ? Text.literal(first) : this.ctx.tr("lookup.action.more", first, chosen.size() - 1);
	}

	private Button go(Row row, Runnable action) {
		Button button = new Button(this.ctx.tr("lookup.go"), action);
		row.placeRight(button, 2, 1, this.screen.host().textWidth(button.label()) + 16, Theme.BUTTON_HEIGHT);
		return button;
	}

	private Row source() {
		Row row = new Row(ROW);
		row.decorate((canvas, self) -> DrawUtil.textClipped(canvas, this.sourceText(), self.x() + 2, self.y() + 5, self.width() - 70, Theme.LABEL));
		Button change = new Button(this.ctx.tr("lookup.source.change"), () -> this.screen.select("sources"));
		row.placeRight(change, 2, 1, this.screen.host().textWidth(change.label()) + 16, Theme.BUTTON_HEIGHT);
		return row;
	}

	private Row paging() {
		ForensicsSettings settings = this.ctx.services().get(ForensicsSettings.class);
		Setting<Boolean> setting = settings.autoPage();
		Row row = new Row(ROW);
		Text label = this.ctx.tr("lookup.autopage");
		this.autoPage = new Checkbox(label, setting.get(), setting::set);
		this.autoPage.tooltip(this.ctx.tr("lookup.autopage.desc", settings.driver().maxPages()));
		row.place(this.autoPage, 2, 1, Checkbox.BOX + 4 + this.screen.host().textWidth(label), Theme.BUTTON_HEIGHT);
		return row;
	}

	private Text sourceText() {
		LogSource active = this.ctx.services().get(Sources.class).active();
		String server = this.ctx.services().get(Sessions.class).server();
		String chosen = server == null ? null : this.ctx.services().get(ServerProfiles.class).get(server).source();
		if (active == null) {
			return this.ctx.tr("lookup.source.none");
		}
		return this.ctx.tr(chosen == null || chosen.equalsIgnoreCase(ServerProfile.AUTO) ? "lookup.source.auto" : "lookup.source", active.displayName());
	}

	private Row results(Session session) {
		Row row = new Row(ROW);
		Text summary = this.ctx.tr("lookup.results.summary", session.store().size(), session.store().players().size());
		row.decorate((canvas, self) -> DrawUtil.textClipped(canvas, summary, self.x() + 2, self.y() + 5, self.width() / 2, Theme.TEXT));
		List<String> tabs = this.ctx.registry(ForensicsTab.REGISTRY).ids();
		int right = 2;
		for (String tab : List.of("map", "timeline", "edits")) {
			if (!tabs.contains(tab)) {
				continue;
			}
			Button button = new Button(this.ctx.tr("tab." + tab), () -> this.screen.select(tab));
			int width = this.screen.host().textWidth(button.label()) + 12;
			row.placeRight(button, right, 1, width, Theme.BUTTON_HEIGHT);
			right += width + 2;
		}
		return row;
	}

	private Row recent(Lookup lookup) {
		Row row = new Row(ROW);
		String ago = TimeUtil.ago(lookup.at(), Instant.now());
		Lookups lookups = this.ctx.services().get(Lookups.class);
		boolean more = lookups.hasMore(lookup);
		int buttons = more ? AGAIN_WIDTH * 2 + 2 : AGAIN_WIDTH;
		row.decorate((canvas, self) -> {
			int agoX = self.x() + self.width() - buttons - 6 - canvas.textWidth(ago);
			DrawUtil.textClipped(canvas, lookup.command(), self.x() + 2, self.y() + 5, agoX - self.x() - 6, Theme.AQUA);
			DrawUtil.text(canvas, ago, agoX, self.y() + 5, Theme.FAINT);
		});
		Button again = new Button(this.ctx.tr("lookup.again"), () -> lookups.rerun(lookup));
		row.placeRight(again, 2, 1, AGAIN_WIDTH, Theme.BUTTON_HEIGHT);
		if (more) {
			Button next = new Button(this.ctx.tr("lookup.more"), () -> lookups.more(lookup));
			next.tooltip(this.ctx.tr("lookup.more.desc", this.ctx.services().get(ForensicsSettings.class).driver().maxPages()));
			row.placeRight(next, AGAIN_WIDTH + 4, 1, AGAIN_WIDTH, Theme.BUTTON_HEIGHT);
		}
		return row;
	}

	private Row header(Text label) {
		Row row = new Row(HEADER);
		row.decorate((canvas, self) -> DrawUtil.sectionHeading(canvas, label, self.x() + 2, self.y() + 3, self.width() - 4));
		return row;
	}

	private Row labelled(Text label) {
		Row row = new Row(ROW);
		row.decorate((canvas, self) -> DrawUtil.textClipped(canvas, label, self.x() + 2, self.y() + 5, self.width() / 2, Theme.LABEL));
		return row;
	}

	private boolean supports(String template) {
		return this.ctx.services().get(Lookups.class).supports(template);
	}

	private Duration duration() {
		if (this.age == CUSTOM) {
			Duration custom = TimeUtil.duration(this.custom);
			return custom == null || custom.toMinutes() < 1 ? null : custom;
		}
		return TimeUtil.duration(AGES.get(this.age));
	}

	private boolean timeOk() {
		if (this.duration() != null) {
			return true;
		}
		this.screen.host().toast(this.ctx.tr("lookup.failed"), this.ctx.tr("lookup.since.custom.bad"));
		return false;
	}

	private void area() {
		if (!this.timeOk()) {
			return;
		}
		List<String> blocks = new ArrayList<>();
		if (this.blocks == ORES) {
			for (OreKind kind : this.ctx.services().get(OreIndex.class).kinds().all()) {
				blocks.addAll(kind.blocks());
			}
		} else if (this.blocks == STORAGE) {
			blocks.addAll(VALUABLES);
		}
		this.sent(this.ctx.services().get(Lookups.class).area(this.radius, this.duration(), this.player.isEmpty() ? null : this.player, blocks, this.actions));
	}

	private void player() {
		if (!this.name.isBlank() && this.timeOk()) {
			this.sent(this.ctx.services().get(Lookups.class).player(this.name, this.duration(), this.actions));
		}
	}

	private void inspect() {
		if (this.ctx.services().get(Lookups.class).inspect() != null) {
			this.screen.close();
		}
	}

	private void sent(List<String> commands) {
		if (commands == null) {
			this.screen.host().toast(this.ctx.tr("lookup.failed"), this.ctx.tr("lookup.unsupported"));
		} else if (commands.isEmpty() && !this.ctx.services().get(ForensicsSettings.class).on()) {
			this.screen.host().toast(this.ctx.tr("lookup.off"), this.ctx.tr("lookup.off.desc"));
		} else if (commands.isEmpty()) {
			this.screen.host().toast(this.ctx.tr("lookup.duplicate"), this.ctx.tr("lookup.duplicate.desc"));
		}
	}

	private Text status() {
		if (!this.ctx.services().get(ForensicsSettings.class).on()) {
			return this.ctx.tr("lookup.off");
		}
		QueryDriver driver = this.ctx.services().get(QueryDriver.class);
		Query current = driver.current();
		if (current != null) {
			Text running = driver.pages() > 0 ? this.ctx.tr("lookup.running.paged", current.command(), driver.page(), driver.pages(), driver.found())
					: this.ctx.tr("lookup.running", current.command(), driver.found());
			int waiting = driver.pending() - 1;
			return waiting > 0 ? this.ctx.tr("lookup.running.more", running, waiting) : running;
		}
		if (driver.pending() > 0) {
			return this.ctx.tr("lookup.queued", driver.pending());
		}
		if (driver.limited()) {
			return this.ctx.tr("lookup.limited", driver.page(), driver.pages());
		}
		return this.ctx.tr("lookup.idle");
	}
}
