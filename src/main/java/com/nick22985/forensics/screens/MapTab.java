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
import com.nick22985.lib.platform.SurfaceColumn;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.CycleButton;
import com.nick22985.lib.ui.widget.Label;
import com.nick22985.lib.util.ColorUtil;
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
	private static final String BY_HEIGHT = "height";
	private static final int CEILING_ABOVE = 2;
	private static final String MINECRAFT = "minecraft:";
	private static final int[] HEIGHT_COLOURS = {0xFF3060FF, 0xFF30D0FF, 0xFF40E040, 0xFFFFE040, 0xFFFF4030};
	private static final int MODE_WIDTH = 110;
	private static final int ZOOM_MIN_WIDTH = 120;
	private final ModuleContext ctx;
	private final MapTerrain ground = new MapTerrain();
	private TabHost screen;
	private Session session;
	private MapView map;
	private String mode = BY_PLAYER;
	private Session viewed;
	private double centreX;
	private double centreZ;
	private double scale;
	private boolean terrain = true;
	private long heightRevision = -1;
	private int lowest;
	private int highest;

	public MapTab(ModuleContext ctx) {
		this.ctx = ctx;
		this.ground.source(this::surface);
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
		this.ground.world(this.session.key());
		PlayerColours colours = this.ctx.services().get(PlayerColours.class);
		ServerClock clock = this.ctx.services().get(ServerClock.class);
		screen.add(new CycleButton<>(this.ctx.tr("map.colour"), List.of(BY_PLAYER, BY_ACTION, BY_HEIGHT), this.mode, value -> this.ctx.tr("map.colour." + value), value -> this.mode = value))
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
		Button ground = screen.add(new CycleButton<>(this.ctx.tr("map.terrain"), List.of(true, false), this.terrain, value -> this.ctx.tr(value ? "map.terrain.on" : "map.terrain.off"), value -> {
			this.terrain = value;
			this.map.showTerrain(value);
		}));
		ground.bounds(me.right() + Theme.GAP, area.y(), WidgetSizeUtil.buttonWidth(screen.host(), this.ctx.tr("map.terrain").append(": ").append(this.ctx.tr("map.terrain.off"))), Theme.BUTTON_HEIGHT);
		ground.tooltip(this.ctx.tr("map.terrain.desc"));
		me = ground;
		if (area.right() - me.right() - Theme.GAP * 2 >= ZOOM_MIN_WIDTH) {
			screen.add(new Label(() -> this.ctx.tr("map.zoom", String.format(Locale.ROOT, "%.2f", this.map.scale()), (int) Math.floor(this.map.centreX()), (int) Math.floor(this.map.centreZ()))).color(Theme.FAINT))
				.bounds(me.right() + Theme.GAP * 2, area.y() + 4, area.right() - me.right() - Theme.GAP * 2, Theme.ROW);
		}
		int top = area.y() + Theme.BUTTON_HEIGHT + Theme.GAP;
		this.map = screen.add(new MapView()
			.edits(() -> this.session.visible())
			.selected(this::selected)
			.player(this::player)
			.colour(edit -> this.colour(colours, edit))
			.terrain(this.ground)
			.showTerrain(this.terrain)
			.describePlace(this::place)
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
		screen.footerNote(() -> BY_HEIGHT.equals(this.mode) && !this.session.visible().isEmpty() ? this.ctx.tr("map.note.height", this.lowest, this.highest) : this.ctx.tr("map.note", this.session.visible().size()));
	}

	@Override
	public void refresh() {
	}

	private int colour(PlayerColours colours, Edit edit) {
		if (BY_ACTION.equals(this.mode)) {
			return 0xFF000000 | EditTextUtil.colour(edit.action());
		}
		if (!BY_HEIGHT.equals(this.mode)) {
			return colours.colour(edit.player());
		}
		if (this.heightRevision != this.session.revision()) {
			this.heightRevision = this.session.revision();
			this.lowest = Integer.MAX_VALUE;
			this.highest = Integer.MIN_VALUE;
			for (Edit each : this.session.visible()) {
				this.lowest = Math.min(this.lowest, each.pos().y());
				this.highest = Math.max(this.highest, each.pos().y());
			}
		}
		double t = this.highest <= this.lowest ? 0.5 : (double) (edit.pos().y() - this.lowest) / (this.highest - this.lowest);
		double scaled = t * (HEIGHT_COLOURS.length - 1);
		int index = Math.min(HEIGHT_COLOURS.length - 2, (int) scaled);
		return 0xFF000000 | ColorUtil.lerp(HEIGHT_COLOURS[index], HEIGHT_COLOURS[index + 1], (float) (scaled - index));
	}

	private SurfaceColumn surface(int x, int z) {
		Position at = this.player();
		if (at == null) {
			return null;
		}
		int fromY = this.ctx.client().world().hasCeiling() ? (int) Math.floor(at.y()) + CEILING_ABOVE : Integer.MAX_VALUE;
		return this.ctx.client().world().surface(x, z, fromY);
	}

	private List<Text> place(int x, int z) {
		SurfaceColumn column = this.terrain ? this.map.ground(x, z) : null;
		if (column == null) {
			return List.of(this.ctx.tr("map.place", x, z));
		}
		return List.of(this.ctx.tr("map.place", x, z), this.ctx.tr("map.ground", column.y(), column.blockId().replace(MINECRAFT, "")));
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
