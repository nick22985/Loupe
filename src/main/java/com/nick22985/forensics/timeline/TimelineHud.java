package com.nick22985.forensics.timeline;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.util.EditTextUtil;
import com.nick22985.forensics.api.util.TimelineUtil;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.hook.HudRenderEvent;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import java.time.Instant;
import java.time.ZoneId;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TimelineHud {
	private static final int TOP = 4;
	private static final int PADDING = 3;
	private static final int BAR = 2;
	private static final int BACKGROUND = 0x90000000;
	private static final int TITLE = 0xFFFFAA00;
	private static final int TRACK = 0xFF404040;
	private static final int FILL = 0xFFFFAA00;
	private final ModuleContext ctx;
	private final TimelinePlayer player;

	public TimelineHud(ModuleContext ctx, TimelinePlayer player) {
		this.ctx = ctx;
		this.player = player;
	}

	public void register() {
		this.ctx.hooks().on(CoreHooks.HUD_RENDER, this::render);
	}

	public Text title() {
		String state = this.player.playing() ? "▶" : "⏸";
		return this.ctx.tr("hud.title", state, this.player.position(), this.player.size(), TimelineUtil.speedLabel(this.player.speed()));
	}

	public Text detail() {
		Edit edit = this.player.current();
		if (edit == null) {
			return this.ctx.tr("hud.start");
		}
		return Text.literal(EditTextUtil.when(edit, ZoneId.systemDefault(), Instant.now()) + "  " + edit.player() + " " + EditTextUtil.symbol(edit.action()) + EditTextUtil.block(edit) + "  " + EditTextUtil.coords(edit.pos()));
	}

	private void render(HudRenderEvent event) {
		if (!this.player.active() || !this.player.settings().hud()) {
			return;
		}
		Canvas canvas = event.canvas();
		Text title = this.title();
		Text detail = this.detail();
		int width = Math.max(canvas.textWidth(title), canvas.textWidth(detail));
		int height = canvas.lineHeight() * 2 + BAR + PADDING;
		int left = (canvas.width() - width) / 2 - PADDING;
		int right = left + width + PADDING * 2;
		canvas.fill(left, TOP, right, TOP + height + PADDING * 2, BACKGROUND);
		int y = TOP + PADDING;
		canvas.text(title, left + PADDING, y, TITLE, true);
		y += canvas.lineHeight();
		Edit edit = this.player.current();
		canvas.text(detail, left + PADDING, y, edit == null ? 0xFFAAAAAA : 0xFF000000 | EditTextUtil.colour(edit.action()), true);
		y += canvas.lineHeight() + 1;
		int track = right - left - PADDING * 2;
		int filled = this.player.size() == 0 ? 0 : track * this.player.position() / this.player.size();
		canvas.fill(left + PADDING, y, left + PADDING + track, y + BAR, TRACK);
		canvas.fill(left + PADDING, y, left + PADDING + filled, y + BAR, FILL);
	}
}
