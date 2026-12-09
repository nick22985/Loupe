package com.nick22985.packettools.packets.rate;

import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.MouseInput;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.Widget;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.packettools.packets.PacketStats;
import com.nick22985.packettools.packets.util.PacketRateUtil;
import com.nick22985.packettools.packets.util.PacketViewUtil;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
public final class RateGraph extends Widget {
	private static final int BAR = 2;
	private static final int TOP = 11;
	private static final int TPS_STRIP = 3;
	private static final int LABELS = 10;
	private static final int IN_COLOR = 0xC055FFFF;
	private static final int OUT_COLOR = 0xC0FFAA00;
	private static final int HOVER = 0x30FFFFFF;
	private static final int SELECTED = 0x40FFFFFF;
	private static final int SHADE_ALPHA = 0x30;
	private static final int TOOLTIP_TYPES = 5;
	private static final float TPS_GOOD = 18.0F;
	private static final float TPS_FAIR = 15.0F;
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

	private final ModuleContext ctx;
	private final Consumer<RateSecond> onSelect;
	private final Map<Long, RateSecond> bySecond = new HashMap<>();
	private List<LagEvent> events = List.of();
	private long end;
	private long selectedFrom = -1;
	private long selectedTo = -1;

	public RateGraph(ModuleContext ctx, Consumer<RateSecond> onSelect) {
		this.ctx = ctx;
		this.onSelect = onSelect;
	}

	public void data(List<RateSecond> seconds, List<LagEvent> events, long end) {
		this.bySecond.clear();
		for (RateSecond second : seconds) {
			this.bySecond.put(second.second(), second);
		}
		this.events = events;
		this.end = end;
	}

	public void selected(long from, long to) {
		this.selectedFrom = from;
		this.selectedTo = to;
	}

	private int plotX() {
		return this.x + 2;
	}

	private int plotY() {
		return this.y + TOP;
	}

	private int plotHeight() {
		return this.height - TOP - TPS_STRIP - 2 - LABELS;
	}

	private int slots() {
		return Math.max(1, Math.min(PacketRate.KEEP_SECONDS, (this.width - 4) / BAR));
	}

	private long first() {
		return this.end - this.slots();
	}

	private int xOf(long millis) {
		double offset = millis / 1000.0 - this.first();
		return this.plotX() + (int) Math.round(Math.max(0, Math.min(this.slots(), offset)) * BAR);
	}

	private long secondAt(double mouseX) {
		int slot = (int) Math.floor((mouseX - this.plotX()) / BAR);
		return slot < 0 || slot >= this.slots() ? Long.MIN_VALUE : this.first() + slot;
	}

	@Override
	public void render(Canvas canvas, int mouseX, int mouseY, float delta) {
		DrawUtil.well(canvas, this.x, this.y, this.width, this.height);
		int plotX = this.plotX();
		int plotY = this.plotY();
		int plotHeight = this.plotHeight();
		int plotWidth = this.slots() * BAR;
		int max = 1;
		for (long second = this.first(); second < this.end; second++) {
			RateSecond rate = this.bySecond.get(second);
			if (rate != null) {
				max = Math.max(max, rate.total());
			}
		}
		int scale = this.scale(max);
		DrawUtil.rect(canvas, plotX, plotY, plotWidth, 1, Theme.SECTION_LINE);
		DrawUtil.rect(canvas, plotX, plotY + plotHeight / 2, plotWidth, 1, Theme.SECTION_LINE);
		DrawUtil.text(canvas, this.ctx.tr("rate.graph.scale", PacketRateUtil.count(scale)), plotX + 2, this.y + 2, Theme.FAINT);
		Text legend = this.ctx.tr("rate.graph.legend");
		DrawUtil.textRight(canvas, legend, this.x + this.width - 4, this.y + 2, Theme.FAINT);
		for (LagEvent event : this.events) {
			int from = this.xOf(event.start());
			int to = Math.max(from + 1, this.xOf(event.end()));
			if (event.end() / 1000.0 < this.first()) {
				continue;
			}
			DrawUtil.rect(canvas, from, plotY, to - from, plotHeight, DrawUtil.withAlpha(event.kind().color(), SHADE_ALPHA));
			DrawUtil.rect(canvas, from, plotY - 2, to - from, 2, event.kind().color());
		}
		if (this.selectedFrom >= 0) {
			int from = this.xOf(this.selectedFrom);
			DrawUtil.rect(canvas, from, plotY, Math.max(BAR, this.xOf(this.selectedTo) - from), plotHeight, SELECTED);
		}
		long hovered = this.contains(mouseX, mouseY) ? this.secondAt(mouseX) : Long.MIN_VALUE;
		int bottom = plotY + plotHeight;
		for (int slot = 0; slot < this.slots(); slot++) {
			long second = this.first() + slot;
			int barX = plotX + slot * BAR;
			if (second == hovered) {
				DrawUtil.rect(canvas, barX, plotY, BAR, plotHeight, HOVER);
			}
			RateSecond rate = this.bySecond.get(second);
			if (rate == null) {
				continue;
			}
			int inHeight = this.height(rate.incoming(), scale, plotHeight);
			int outHeight = this.height(rate.outgoing(), scale, plotHeight);
			DrawUtil.rect(canvas, barX, bottom - inHeight, BAR, inHeight, IN_COLOR);
			DrawUtil.rect(canvas, barX, bottom - inHeight - outHeight, BAR, outHeight, OUT_COLOR);
			DrawUtil.rect(canvas, barX, bottom + 2, BAR, TPS_STRIP, this.tpsColor(rate.tps()));
		}
		int labelY = bottom + 2 + TPS_STRIP + 2;
		DrawUtil.text(canvas, TIME.format(Instant.ofEpochSecond(this.first())), plotX, labelY, Theme.FAINT);
		DrawUtil.textRight(canvas, Text.literal(TIME.format(Instant.ofEpochSecond(this.end))), plotX + plotWidth, labelY, Theme.FAINT);
		Text tps = this.ctx.tr("rate.graph.tps");
		DrawUtil.textCentered(canvas, tps, plotX + plotWidth / 2, labelY, Theme.DIM);
	}

	private int scale(int max) {
		int step = 10;
		while (step < max) {
			if (step * 2 >= max) {
				return step * 2;
			}
			if (step * 5 >= max) {
				return step * 5;
			}
			step *= 10;
		}
		return step;
	}

	private int height(int count, int scale, int plotHeight) {
		if (count <= 0) {
			return 0;
		}
		return Math.max(1, Math.round(count * (float) plotHeight / scale));
	}

	private int tpsColor(float tps) {
		if (tps < 0) {
			return Theme.DIM;
		}
		return tps >= TPS_GOOD ? Theme.GREEN : tps >= TPS_FAIR ? Theme.YELLOW : Theme.RED;
	}

	@Override
	public List<Text> tooltip(int mouseX, int mouseY) {
		long second = this.secondAt(mouseX);
		if (second == Long.MIN_VALUE) {
			return null;
		}
		List<Text> lines = new ArrayList<>();
		lines.add(Text.literal(TIME.format(Instant.ofEpochSecond(second))));
		RateSecond rate = this.bySecond.get(second);
		if (rate == null) {
			lines.add(this.ctx.tr("rate.graph.nothing").withStyle(Style.EMPTY.withColor(Formatting.GRAY)));
		} else {
			lines.add(this.ctx.tr("rate.graph.counts", rate.total(), rate.incoming(), rate.outgoing()));
			if (rate.tps() >= 0) {
				lines.add(this.ctx.tr("rate.graph.second_tps", PacketRateUtil.tps(rate.tps())).withStyle(Style.EMPTY.withColor(Formatting.GRAY)));
			}
			for (Map.Entry<String, PacketStats> entry : PacketRateUtil.top(rate.types(), TOOLTIP_TYPES)) {
				lines.add(Text.literal(PacketViewUtil.display(entry.getKey()) + "  " + entry.getValue().total()).withStyle(Style.EMPTY.withColor(Formatting.GRAY)));
			}
		}
		long start = second * 1000L;
		for (LagEvent event : this.events) {
			if (event.overlaps(start, start + 1000L)) {
				lines.add(this.ctx.tr("lag." + event.kind().key()).withStyle(Style.EMPTY.withColor(Formatting.RED)));
			}
		}
		lines.add(this.ctx.tr("rate.graph.click").withStyle(Style.EMPTY.withColor(Formatting.DARK_GRAY)));
		return lines;
	}

	@Override
	public boolean mouseClicked(MouseInput input) {
		if (!input.left()) {
			return false;
		}
		long second = this.secondAt(input.x());
		if (second == Long.MIN_VALUE) {
			return false;
		}
		RateSecond rate = this.bySecond.get(second);
		this.onSelect.accept(rate != null ? rate : new RateSecond(second, 0, 0, -1, Map.of()));
		this.playClick();
		return true;
	}
}
