package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.Undo;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.forensics.api.PlayerColours;
import com.nick22985.forensics.api.PlayerFilter;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.TabHost;
import com.nick22985.forensics.api.util.TabUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.Row;
import com.nick22985.lib.ui.widget.RowList;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.ModalUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class PlayersTab implements ForensicsTab {
	private static final int ROW_HEIGHT = 16;
	private static final int SWATCH = 10;
	private static final int NAME_X = 24;
	private static final int HEAD = 12;
	private static final int STRIPE = 3;
	private static final int NAME_WIDTH = 110;
	private final ModuleContext ctx;
	private TabHost screen;
	private Session session;
	private RowList list;
	private Button showAll;

	public PlayersTab(ModuleContext ctx) {
		this.ctx = ctx;
	}

	@Override
	public String id() {
		return "players";
	}

	@Override
	public Text title() {
		return this.ctx.tr("tab.players");
	}

	@Override
	public String group() {
		return PEOPLE;
	}

	@Override
	public String badge(Session session) {
		return Integer.toString(session.store().players().size());
	}

	@Override
	public long revision() {
		Session session = this.screen == null ? null : this.screen.session();
		long base = session == null ? 0 : session.store().revision() * 31 + session.filter().revision();
		return base * 17 + this.ctx.services().get(PlayerColours.class).revision();
	}

	@Override
	public void build(TabHost screen, Rect area) {
		this.screen = screen;
		this.session = screen.session();
		this.list = screen.add(new RowList());
		this.list.bounds(area.x(), area.y(), area.width(), area.height());
		this.showAll = screen.footer(this.ctx.tr("players.show_all"), () -> this.session.filter().clearAccepted());
		screen.footerNote(() -> this.ctx.tr("players.summary", this.session.store().players().size(), this.session.filter().accepted().size()));
		this.refresh();
	}

	@Override
	public void refresh() {
		List<Map.Entry<String, Integer>> players = new ArrayList<>(this.session.store().players().entrySet());
		players.sort(Comparator.comparing((Map.Entry<String, Integer> entry) -> -entry.getValue()).thenComparing(Map.Entry::getKey));
		List<Row> rows = new ArrayList<>();
		for (Map.Entry<String, Integer> entry : players) {
			rows.add(this.row(entry.getKey(), entry.getValue()));
		}
		if (rows.isEmpty()) {
			rows.add(TabUtil.textRow(this.ctx.tr("players.empty"), Theme.FAINT));
		}
		this.list.rows(rows);
		this.showAll.enabled(!this.session.filter().accepted().isEmpty());
	}

	private Row row(String player, int count) {
		PlayerFilter filter = this.session.filter();
		PlayerColours colours = this.ctx.services().get(PlayerColours.class);
		boolean hidden = filter.hidden(player);
		boolean accepted = filter.accepted(player);
		Row row = new Row(ROW_HEIGHT);
		row.decorate((canvas, self) -> {
			String head = this.ctx.client().player().skinTexture(player);
			if (head == null) {
				DrawUtil.swatch(canvas, self.x() + 4, self.y() + (ROW_HEIGHT - SWATCH) / 2, SWATCH, SWATCH, colours.colour(player) & 0xFFFFFF, false);
			} else {
				DrawUtil.rect(canvas, self.x() + 4, self.y() + (ROW_HEIGHT - HEAD) / 2, STRIPE, HEAD, colours.colour(player));
				DrawUtil.head(canvas, head, self.x() + 5 + STRIPE, self.y() + (ROW_HEIGHT - HEAD) / 2, HEAD);
			}
			DrawUtil.textClipped(canvas, player, self.x() + NAME_X, self.y() + 4, NAME_WIDTH, hidden ? Theme.FAINT : Theme.TEXT);
			DrawUtil.text(canvas, this.ctx.tr("players.count", count), self.x() + NAME_X + NAME_WIDTH + Theme.GAP, self.y() + 4, Theme.LABEL);
		});
		row.onClick(input -> {
			if (input.left() && input.x() < row.x() + NAME_X) {
				ModalUtil.color(this.screen.screen(), this.ctx.tr("players.colour", player), colours.colour(player) & 0xFFFFFF, rgb -> colours.set(player, 0xFF000000 | rgb));
			}
		});
		row.tooltip(() -> List.of(Text.literal(player), this.ctx.tr("players.colour_hint")));
		int right = 2;
		right = TabUtil.rowButton(this.screen.host(), row, new Button(this.ctx.tr("players.remove"), () -> ModalUtil.confirmDanger(this.screen.screen(), this.ctx.tr("players.remove.title"),
			this.ctx.tr("players.remove.message", count, player), this.ctx.tr("players.remove"), () -> this.ctx.services().get(Undo.class).removePlayer(this.session, player, ForensicsCommandUtil.message("undo.remove_player", player)))).labelColor(Theme.RED), right);
		right = TabUtil.rowButton(this.screen.host(), row, new Button(this.ctx.tr(hidden ? "players.show" : "players.hide"), () -> {
			if (hidden) {
				filter.show(player);
			} else {
				this.ctx.services().get(Undo.class).hide(this.session, player, ForensicsCommandUtil.message("undo.hide", player));
			}
		}), right);
		TabUtil.rowButton(this.screen.host(), row, new Button(this.ctx.tr("players.only"), () -> {
			if (accepted) {
				filter.unaccept(player);
			} else {
				filter.accept(player);
			}
		}).selected(accepted), right);
		return row;
	}
}
