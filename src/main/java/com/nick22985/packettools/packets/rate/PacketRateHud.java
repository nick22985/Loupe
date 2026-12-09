package com.nick22985.packettools.packets.rate;

import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.hook.HudRenderEvent;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.Theme;
import com.nick22985.packettools.packets.PacketSettings;
import com.nick22985.packettools.packets.util.PacketRateUtil;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
public final class PacketRateHud {
	private static final int MARGIN = 2;
	private static final int PADDING = 2;
	private static final int BACKGROUND = 0x90000000;
	private static final long RECENT_MS = 5000L;

	private final ModuleContext ctx;
	private final PacketSettings settings;
	private final PacketRate rate;

	public PacketRateHud(ModuleContext ctx, PacketSettings settings, PacketRate rate) {
		this.ctx = ctx;
		this.settings = settings;
		this.rate = rate;
	}

	public void register() {
		this.ctx.hooks().on(CoreHooks.HUD_RENDER, this::render);
	}

	private void render(HudRenderEvent event) {
		if (!this.settings.hud()) {
			return;
		}
		RateSummary summary = this.rate.summary();
		Text line = this.ctx.tr("hud.line", PacketRateUtil.count(summary.secondIn()), PacketRateUtil.count(summary.secondOut()), PacketRateUtil.count(summary.minute()), PacketRateUtil.tps(summary.tps()));
		LagEvent recent = this.rate.latest(System.currentTimeMillis() - RECENT_MS);
		Canvas canvas = event.canvas();
		int width = canvas.textWidth(line);
		Text lag = null;
		if (recent != null) {
			lag = this.ctx.tr("hud.lag", this.ctx.tr("lag." + recent.kind().key()));
			width = Math.max(width, canvas.textWidth(lag));
		}
		int height = canvas.lineHeight() * (lag == null ? 1 : 2);
		canvas.fill(MARGIN, MARGIN, MARGIN + width + PADDING * 2, MARGIN + height + PADDING * 2, BACKGROUND);
		canvas.text(line, MARGIN + PADDING, MARGIN + PADDING, Theme.TEXT, true);
		if (lag != null) {
			canvas.text(lag, MARGIN + PADDING, MARGIN + PADDING + canvas.lineHeight(), recent.kind().color(), true);
		}
	}
}
