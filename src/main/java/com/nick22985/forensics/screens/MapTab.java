package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.forensics.api.PlayerColours;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.ServerClock;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.TabHost;
import com.nick22985.forensics.api.Teleporter;
import com.nick22985.forensics.api.util.EditTextUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.Position;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.CycleButton;
import com.nick22985.lib.ui.widget.Label;
import com.nick22985.lib.util.WidgetSizeUtil;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class MapTab implements ForensicsTab {
	private static final String BY_PLAYER = "player";
	private static final String BY_ACTION = "action";
	private static final int MODE_WIDTH = 110;
	private final ModuleContext ctx;
	private TabHost screen;
	private Session session;
	private MapView map;
	private String mode = BY_PLAYER;
	private Session viewed;
	private double centreX;
	private double centreZ;
	private double scale;

	public MapTab(ModuleContext ctx) {
		this.ctx = ctx;
	}

	@Override
	public String id() {
		return "map";
	}

	@Override
	public Text title() {
		return this.ctx.tr("tab.map");
	}

	@Override
	public long revision() {
		Session session = this.screen == null ? null : this.screen.session();
		long base = session == null ? 0 : session.revision();
		return base * 17 + this.ctx.services().get(PlayerColours.class).revision();
	}

	@Override
	public void build(TabHost screen, Rect area) {
		this.screen = screen;
		this.session = screen.session();
		PlayerColours colours = this.ctx.services().get(PlayerColours.class);
		ServerClock clock = this.ctx.services().get(ServerClock.class);
		screen.add(new CycleButton<>(this.ctx.tr("map.colour"), List.of(BY_PLAYER, BY_ACTION), this.mode, value -> this.ctx.tr("map.colour." + value), value -> this.mode = value))
			.bounds(area.x(), area.y(), MODE_WIDTH, Theme.BUTTON_HEIGHT);
		Text fitLabel = this.ctx.tr("map.fit");
		Button fit = screen.add(new Button(fitLabel, () -> this.map.fit()));
		fit.bounds(area.x() + MODE_WIDTH + Theme.GAP, area.y(), WidgetSizeUtil.buttonWidth(screen.host(), fitLabel), Theme.BUTTON_HEIGHT);
		fit.tooltip(this.ctx.tr("map.fit.desc"));
		Text meLabel = this.ctx.tr("map.me");
		Button me = screen.add(new Button(meLabel, () -> {
			Position at = this.player();
			if (at != null) {
				this.map.centre(at.x(), at.z());
			}
		}));
		me.bounds(fit.right() + Theme.GAP, area.y(), WidgetSizeUtil.buttonWidth(screen.host(), meLabel), Theme.BUTTON_HEIGHT);
		me.tooltip(this.ctx.tr("map.me.desc"));
		screen.add(new Label(() -> this.ctx.tr("map.zoom", String.format(Locale.ROOT, "%.2f", this.map.scale()), (int) Math.floor(this.map.centreX()), (int) Math.floor(this.map.centreZ()))).color(Theme.FAINT))
			.bounds(me.right() + Theme.GAP * 2, area.y() + 4, area.right() - me.right() - Theme.GAP * 2, Theme.ROW);
		int top = area.y() + Theme.BUTTON_HEIGHT + Theme.GAP;
		this.map = screen.add(new MapView()
			.edits(() -> this.session.visible())
			.selected(this::selected)
			.player(this::player)
			.colour(edit -> BY_ACTION.equals(this.mode) ? 0xFF000000 | EditTextUtil.colour(edit.action()) : colours.colour(edit.player()))
			.describe(edit -> List.of(Text.literal(EditTextUtil.summary(edit, clock.zone(), Instant.now())), this.ctx.tr("map.y", edit.pos().y()), this.ctx.tr("map.hint")))
			.onSelect(edit -> this.ctx.services().get(Selection.class).select(this.session, edit))
			.onTeleport(this::teleport));
		this.map.bounds(area.x(), top, area.width(), area.bottom() - top);
		if (this.viewed == this.session) {
			this.map.view(this.centreX, this.centreZ, this.scale);
		}
		this.map.onView(() -> {
			this.viewed = this.session;
			this.centreX = this.map.centreX();
			this.centreZ = this.map.centreZ();
			this.scale = this.map.scale();
		});
		screen.footerNote(() -> this.ctx.tr("map.note", this.session.visible().size()));
	}

	@Override
	public void refresh() {
	}

	private Position player() {
		if (!this.ctx.client().world().present() || !Objects.equals(this.ctx.client().world().dimension(), this.session.key().dimension())) {
			return null;
		}
		return this.ctx.client().player().position();
	}

	private Edit selected() {
		Selection selection = this.ctx.services().get(Selection.class);
		return selection.session() == this.session ? selection.edit() : null;
	}

	private void teleport(Edit edit) {
		this.ctx.services().get(Selection.class).select(this.session, edit);
		this.ctx.services().get(Teleporter.class).teleport(edit.pos(), edit.world());
		this.screen.close();
	}
}
