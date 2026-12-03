package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.Deposit;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.forensics.api.Insight;
import com.nick22985.forensics.api.OreIndex;
import com.nick22985.forensics.api.RatioPeriod;
import com.nick22985.forensics.api.RatioResult;
import com.nick22985.forensics.api.RatioTally;
import com.nick22985.forensics.api.Ratios;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.ServerClock;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.TabHost;
import com.nick22985.forensics.api.Teleporter;
import com.nick22985.forensics.api.query.QueryStatus;
import com.nick22985.forensics.api.util.EditTextUtil;
import com.nick22985.forensics.api.util.InsightUtil;
import com.nick22985.forensics.api.util.OreUtil;
import com.nick22985.forensics.api.util.TabUtil;
import com.nick22985.forensics.api.util.TimeUtil;
import com.nick22985.forensics.screens.util.ScreenUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.Dropdown;
import com.nick22985.lib.ui.widget.Label;
import com.nick22985.lib.ui.widget.Row;
import com.nick22985.lib.ui.widget.RowList;
import com.nick22985.lib.util.DrawUtil;
import java.time.Duration;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class OresTab implements ForensicsTab {
	private static final String ALL = "";
	private static final int PLAYER_WIDTH = 120;
	private static final int ROW_HEIGHT = 14;
	private final ModuleContext ctx;
	private TabHost screen;
	private Session session;
	private RowList list;
	private Button ratio;
	private String player = ALL;
	private String ratioPlayer;
	private final List<RatioResult> results = new ArrayList<>();
	private int periods;
	private RatioTally total;
	private int run;
	private long ratioRevision;

	public OresTab(ModuleContext ctx) {
		this.ctx = ctx;
	}

	@Override
	public String id() {
		return "ores";
	}

	@Override
	public Text title() {
		return this.ctx.tr("tab.ores");
	}

	@Override
	public String group() {
		return PEOPLE;
	}

	@Override
	public long revision() {
		Session session = this.screen == null ? null : this.screen.session();
		long base = session == null ? 0 : session.revision();
		return (base * 31 + this.ctx.services().get(OreIndex.class).revision()) * 31 + this.ctx.services().get(Selection.class).revision() * 17 + this.ratioRevision;
	}

	@Override
	public void build(TabHost screen, Rect area) {
		this.screen = screen;
		if (this.session != screen.session()) {
			this.player = ALL;
			this.clearRatio();
		}
		this.session = screen.session();
		List<String> players = new ArrayList<>();
		players.add(ALL);
		TreeSet<String> miners = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
		for (Deposit deposit : this.deposits()) {
			miners.addAll(deposit.players());
		}
		players.addAll(miners);
		if (!players.contains(this.player)) {
			this.player = ALL;
		}
		screen.add(new Dropdown<>(players, this.player, name -> name.isEmpty() ? this.ctx.tr("ores.all") : Text.literal(name), name -> {
			this.player = name;
			this.refresh();
		})).bounds(area.x(), area.y(), PLAYER_WIDTH, Theme.BUTTON_HEIGHT);
		Ratios ratios = this.ctx.services().get(Ratios.class);
		this.ratio = screen.add(new Button(this.ctx.tr("ores.ratio"), this::ratio));
		this.ratio.bounds(area.x() + PLAYER_WIDTH + Theme.GAP, area.y(), 60, Theme.BUTTON_HEIGHT);
		this.ratio.tooltip(ratios.supported() ? this.ctx.tr("ores.ratio.desc") : this.ctx.tr("ores.ratio.unsupported"));
		screen.add(new Label(this.ctx.tr("ores.hint")).color(Theme.FAINT)).bounds(this.ratio.right() + Theme.GAP * 2, area.y() + 4, area.right() - this.ratio.right() - Theme.GAP * 2, Theme.ROW);
		int top = area.y() + Theme.BUTTON_HEIGHT + Theme.GAP;
		this.list = screen.add(new RowList());
		this.list.bounds(area.x(), top, area.width(), area.bottom() - top);
		screen.footerNote(() -> this.ctx.tr("ores.count", this.deposits().size()));
		this.refresh();
	}

	@Override
	public void refresh() {
		this.ratio.enabled(this.ctx.services().get(Ratios.class).supported() && !this.player.isEmpty());
		List<Row> rows = new ArrayList<>();
		if (!this.player.isEmpty()) {
			this.insightRows(rows);
		}
		if (this.ratioPlayer != null && this.ratioPlayer.equals(this.player)) {
			this.ratioRows(rows);
		}
		Edit selected = this.ctx.services().get(Selection.class).edit();
		for (Deposit deposit : this.deposits()) {
			if (this.player.isEmpty() || deposit.minedBy(this.player)) {
				rows.add(this.row(deposit, selected));
			}
		}
		if (rows.isEmpty()) {
			rows.add(TabUtil.textRow(this.ctx.tr("ores.empty"), Theme.FAINT));
		}
		this.list.rows(rows);
	}

	private List<Deposit> deposits() {
		return this.ctx.services().get(OreIndex.class).deposits(this.session);
	}

	private Row row(Deposit deposit, Edit selected) {
		ZoneId zone = this.ctx.services().get(ServerClock.class).zone();
		Row row = new Row(ROW_HEIGHT);
		row.selected(selected != null && deposit.edits().contains(selected));
		Button teleport = new Button(this.ctx.tr("ores.tp"), () -> this.teleport(deposit));
		int buttonsLeft = TabUtil.rowButton(this.screen.host(), row, teleport, 2);
		row.decorate((canvas, self) -> {
			int y = self.y() + 3;
			int x = self.x() + 4;
			DrawUtil.text(canvas, "#" + deposit.number(), x, y, Theme.GOLD);
			DrawUtil.textClipped(canvas, ScreenUtil.title(deposit.kind().id()), x + 24, y, 66, Theme.TEXT);
			DrawUtil.text(canvas, "x" + deposit.size(), x + 92, y, Theme.LABEL);
			DrawUtil.text(canvas, TimeUtil.shortTime(deposit.first(), zone), x + 116, y, Theme.LABEL);
			DrawUtil.text(canvas, EditTextUtil.coords(deposit.firstEdit().pos()), x + 182, y, Theme.AQUA);
			int playersX = x + 258;
			DrawUtil.textClipped(canvas, String.join(", ", deposit.players()), playersX, y, self.right() - buttonsLeft - playersX - Theme.GAP, Theme.TEXT);
		});
		row.onClick(input -> {
			this.ctx.services().get(Selection.class).select(this.session, deposit.firstEdit());
			if (input.right()) {
				this.teleport(deposit);
			}
		});
		row.tooltip(() -> List.of(this.ctx.tr("ores.deposit", deposit.number(), ScreenUtil.title(deposit.kind().id()), deposit.size()),
			this.ctx.tr("ores.when", TimeUtil.shortTime(deposit.first(), zone), TimeUtil.shortTime(deposit.last(), zone)), this.ctx.tr("ores.row_hint")));
		return row;
	}

	private void teleport(Deposit deposit) {
		Edit edit = deposit.firstEdit();
		this.ctx.services().get(Selection.class).select(this.session, edit);
		this.ctx.services().get(Teleporter.class).teleport(edit.pos(), edit.world());
		this.screen.close();
	}

	private void insightRows(List<Row> rows) {
		Duration gap = Duration.ofMinutes(this.ctx.services().get(ForensicsSettings.class).gapMinutes());
		Insight insight = InsightUtil.insight(this.player, this.session.store().player(this.player), this.deposits(), gap);
		rows.add(TabUtil.heading(this.ctx.tr("ores.insight.title", this.player)));
		rows.add(TabUtil.textRow(this.ctx.tr("ores.insight.rate", insight.deposits(), InsightUtil.rate(insight.hours()), InsightUtil.rate(insight.depositsPerHour())), Theme.TEXT));
		rows.add(TabUtil.textRow(this.ctx.tr("ores.insight.path", InsightUtil.percent(insight.straightness()), InsightUtil.percent(insight.beeline())), insight.suspicious() ? Theme.RED : Theme.TEXT));
	}

	private void ratioRows(List<Row> rows) {
		ZoneId zone = this.ctx.services().get(ServerClock.class).zone();
		rows.add(TabUtil.heading(this.ctx.tr("ores.ratio.title", this.ratioPlayer)));
		if (this.periods == 0) {
			rows.add(TabUtil.textRow(this.ctx.tr("ores.ratio.none"), Theme.FAINT));
			return;
		}
		rows.add(TabUtil.textRow(this.ctx.tr("ores.ratio.progress", this.results.size(), this.periods), Theme.FAINT));
		for (RatioResult result : this.results) {
			RatioPeriod period = result.period();
			Text line = this.ctx.tr("ores.ratio.period", TimeUtil.shortTime(period.from(), zone), TimeUtil.shortTime(period.to(), zone), period.deposits().size(), OreUtil.ratio(result.tally()));
			if (result.status() != QueryStatus.FINISHED) {
				line = Text.join(List.of(line, Text.literal(" "), this.ctx.tr("ores.ratio.incomplete")));
			}
			rows.add(TabUtil.textRow(line, result.status() == QueryStatus.FINISHED ? Theme.TEXT : Theme.GOLD));
		}
		if (this.total != null) {
			rows.add(TabUtil.textRow(this.ctx.tr("ores.ratio.total", OreUtil.ratio(this.total), this.total.host(), this.total.ore()), Theme.GREEN));
		}
	}

	private void clearRatio() {
		this.run++;
		this.ratioPlayer = null;
		this.results.clear();
		this.total = null;
		this.periods = 0;
		this.ratioRevision++;
	}

	private void ratio() {
		if (this.player.isEmpty()) {
			return;
		}
		this.clearRatio();
		int run = this.run;
		this.ratioPlayer = this.player;
		Ratios ratios = this.ctx.services().get(Ratios.class);
		List<RatioPeriod> periods = ratios.periods(this.session, this.player);
		this.periods = periods.size();
		if (!periods.isEmpty()) {
			ratios.query(this.player, periods, result -> {
				if (run == this.run) {
					this.results.add(result);
					this.ratioRevision++;
				}
			}, tally -> {
				if (run == this.run) {
					this.total = tally;
					this.ratioRevision++;
				}
			});
		}
		this.refresh();
	}
}
