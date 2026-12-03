package com.nick22985.forensics.render;

import com.nick22985.forensics.api.Cursor;
import com.nick22985.forensics.api.Deposit;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.HudPlacement;
import com.nick22985.forensics.api.HudPlacements;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.util.EditTextUtil;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.hook.HudRenderEvent;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.Rect;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class HudReadout {
	private static final int PADDING = 3;
	private static final int BACKGROUND = 0x90000000;
	private static final int TITLE = 0xFFFFAA00;
	private static final int DETAIL = 0xFFAAAAAA;
	private static final int DEPOSIT = 0xFF55FFFF;
	private final ModuleContext ctx;
	private final RenderState state;
	private long cachedKey = Long.MIN_VALUE;
	private Session cachedSession;
	private int index;
	private int total;
	private Deposit deposit;
	private HudPlacement placement;

	public HudReadout(ModuleContext ctx, RenderState state) {
		this.ctx = ctx;
		this.state = state;
	}

	public void register() {
		this.placement = this.ctx.services().get(HudPlacements.class).register("cursor", this.ctx.tr("hud.name"),
				this.ctx.config().decimal("hud_x", 0.0, 0, 1).hidden(), this.ctx.config().decimal("hud_y", 0.0, 0, 1).hidden());
		this.ctx.hooks().on(CoreHooks.HUD_RENDER, this::render);
	}

	public List<HudLine> lines() {
		Selection selection = this.state.selection();
		Session session = this.state.session();
		Edit edit = selection.edit();
		if (edit == null || session == null || selection.session() != session) {
			return List.of();
		}
		this.refresh(session, selection);
		List<HudLine> lines = new ArrayList<>();
		lines.add(new HudLine(this.ctx.tr("hud.title", this.index, this.total), TITLE));
		lines.add(new HudLine(Text.literal(edit.player()), this.state.colours().colour(edit.player()) | 0xFF000000));
		lines.add(new HudLine(Text.literal(EditTextUtil.symbol(edit.action()) + " " + EditTextUtil.block(edit)), EditTextUtil.colour(edit.action()) | 0xFF000000));
		lines.add(new HudLine(Text.literal(EditTextUtil.coords(edit.pos()) + "  " + EditTextUtil.when(edit, ZoneId.systemDefault(), Instant.now())), DETAIL));
		if (this.deposit != null) {
			lines.add(new HudLine(this.ctx.tr("hud.deposit", this.deposit.number(), this.deposit.kind().id()), DEPOSIT));
		}
		return lines;
	}

	private void refresh(Session session, Selection selection) {
		long key = selection.revision() * 31 + session.revision();
		if (key == this.cachedKey && session == this.cachedSession) {
			return;
		}
		Cursor cursor = this.ctx.services().get(Cursor.class);
		this.index = cursor.index() + 1;
		this.total = cursor.visible().size();
		this.deposit = this.state.ores().depositOf(session, selection.edit());
		this.cachedKey = key;
		this.cachedSession = session;
	}

	private void render(HudRenderEvent event) {
		if (!this.state.settings().hud()) {
			return;
		}
		List<HudLine> lines = this.lines();
		if (lines.isEmpty()) {
			return;
		}
		Canvas canvas = event.canvas();
		int width = 0;
		for (HudLine line : lines) {
			width = Math.max(width, canvas.textWidth(line.text()));
		}
		int height = lines.size() * canvas.lineHeight();
		Rect box = this.placement.place(canvas.width(), canvas.height(), width + PADDING * 2, height + PADDING * 2);
		canvas.fill(box.x(), box.y(), box.right(), box.bottom(), BACKGROUND);
		int y = box.y() + PADDING;
		for (HudLine line : lines) {
			canvas.text(line.text(), box.x() + PADDING, y, line.colour(), true);
			y += canvas.lineHeight();
		}
	}
}
