package com.nick22985.packettools.packets.rate;

import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.packettools.packets.util.PacketRateUtil;
import com.nick22985.packettools.packets.util.PacketViewUtil;
import java.util.List;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
public final class LagText {
	private final ModuleContext ctx;

	public LagText(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public Text name(LagEvent event) {
		return this.ctx.tr("lag." + event.kind().key());
	}

	public Text hint(LagEvent event) {
		return this.ctx.tr("lag." + event.kind().key() + ".hint");
	}

	public Text cause(LagEvent event) {
		if (PacketRateUtil.gcCaused(event)) {
			return this.ctx.tr("lag.cause.gc", PacketRateUtil.duration(event.gc()));
		}
		LagCulprit culprit = PacketRateUtil.blame(event);
		if (culprit != null) {
			return Text.literal(PacketViewUtil.display(culprit.name()) + " " + PacketRateUtil.ratio(culprit));
		}
		return this.ctx.tr(event.settled() ? "lag.cause.none" : "lag.cause.pending");
	}

	public Text description(LagEvent event) {
		Text text = switch (event.kind()) {
			case FREEZE -> this.ctx.tr("lag.freeze.detail", PacketRateUtil.duration(event.value()));
			case STALL -> this.ctx.tr("lag.stall.detail", PacketRateUtil.duration(event.value()));
			case SLOW -> this.ctx.tr("lag.slow.detail", PacketRateUtil.duration(event.value()), PacketRateUtil.tps(PacketRateUtil.slowTps(event)));
			case FLOOD -> this.ctx.tr("lag.flood.detail", PacketRateUtil.count(event.value()), PacketRateUtil.duration(event.duration()));
		};
		if (event.gc() > 0) {
			return Text.join(List.of(text, Text.literal(", "), this.ctx.tr("lag.gc", PacketRateUtil.duration(event.gc()))));
		}
		return text;
	}
}
