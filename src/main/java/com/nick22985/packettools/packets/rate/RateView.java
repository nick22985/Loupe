package com.nick22985.packettools.packets.rate;

import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.WidgetGroup;
import com.nick22985.lib.ui.widget.LineList;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.packettools.packets.util.PacketRateUtil;
import com.nick22985.packettools.packets.util.PacketViewUtil;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * @author nick22985 Created on 12/8/26 for NBT-Editor
 */
public final class RateView extends WidgetGroup {
	private static final int LINE = 11;
	private static final int TILE_HEIGHT = 24;
	private static final int TILES = 5;
	private static final int GRAPH_MIN = 70;
	private static final int DETAIL_HEADER = 40;
	private static final int TIME_WIDTH = 46;
	private static final int KIND_WIDTH = 72;
	private static final int VALUE_WIDTH = 46;
	private static final int COUNT_WIDTH = 34;
	private static final int STRIP = 2;
	private static final float TPS_GOOD = 18.0F;
	private static final float TPS_FAIR = 15.0F;
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

	private final ModuleContext ctx;
	private final LagText text;
	private final RateGraph graph;
	private final LineList eventList;
	private final LineList detailList;
	private PacketRate rate;
	private List<RateSecond> seconds = List.of();
	private List<LagEvent> events = List.of();
	private RateSummary summary = RateSummary.EMPTY;
	private LagEvent selectedEvent;
	private RateSecond selectedSecond;
	private List<LagCulprit> detail = List.of();
	private int hoveredEvent = -1;
	private int hoveredDetail = -1;
	private Runnable onSelect = () -> {
	};

	public RateView(ModuleContext ctx, PacketRate rate) {
		this.ctx = ctx;
		this.text = new LagText(ctx);
		this.rate = rate;
		this.graph = this.add(new RateGraph(ctx, this::selectSecond));
		this.eventList = this.add(new LineList(LINE));
		this.eventList.painter(this::paintEvent).onSelect(index -> this.selectEvent(this.events.get(this.events.size() - 1 - index)));
		this.eventList.tooltip(this::eventTooltip);
		this.detailList = this.add(new LineList(LINE));
		this.detailList.framed(false);
		this.detailList.painter(this::paintDetail).onSelect(index -> this.detailList.selected(-1));
		this.detailList.tooltip(this::detailTooltip);
	}

	public RateView onSelect(Runnable onSelect) {
		this.onSelect = onSelect;
		return this;
	}

	public void rate(PacketRate rate) {
		this.rate = rate;
		this.selectedEvent = null;
		this.selectedSecond = null;
		this.refresh();
	}

	public LagEvent selectedEvent() {
		return this.selectedEvent;
	}

	public long[] range() {
		if (this.selectedEvent != null) {
			return new long[] {this.selectedEvent.start() - PacketRate.CONTEXT_MS, this.selectedEvent.end() + PacketRate.CONTEXT_MS};
		}
		if (this.selectedSecond != null) {
			return new long[] {this.selectedSecond.start(), this.selectedSecond.start() + 1000L};
		}
		return null;
	}

	@Override
	protected void onLayout() {
		int graphY = this.y + TILE_HEIGHT + Theme.GAP;
		int graphHeight = Math.max(GRAPH_MIN, (this.height - TILE_HEIGHT) * 2 / 5);
		this.graph.bounds(this.x, graphY, this.width, graphHeight);
		int listY = graphY + graphHeight + Theme.GAP;
		int listWidth = this.width / 2;
		this.eventList.bounds(this.x, listY + LINE, listWidth, this.bottom() - listY - LINE);
		int detailX = this.x + listWidth + Theme.GAP;
		int detailWidth = this.width - listWidth - Theme.GAP;
		this.detailList.bounds(detailX + 2, listY + DETAIL_HEADER, detailWidth - 3, this.bottom() - listY - DETAIL_HEADER - 1);
	}

	public void refresh() {
		this.seconds = this.rate.seconds();
		this.events = this.rate.events();
		this.summary = this.rate.summary();
		this.graph.data(this.seconds, this.events, this.rate.end());
		this.eventList.count(this.events.size());
		if (this.selectedEvent != null) {
			LagEvent match = null;
			for (LagEvent event : this.events) {
				if (event.kind() == this.selectedEvent.kind() && event.start() == this.selectedEvent.start()) {
					match = event;
				}
			}
			this.selectedEvent = match;
		}
		int selectedIndex = -1;
		for (int i = 0; i < this.events.size(); i++) {
			if (this.events.get(this.events.size() - 1 - i) == this.selectedEvent) {
				selectedIndex = i;
			}
		}
		this.eventList.selected(selectedIndex);
		this.detail();
	}

	private void selectEvent(LagEvent event) {
		this.selectedEvent = event;
		this.selectedSecond = null;
		this.detailList.scroll(0);
		this.detail();
		this.onSelect.run();
	}

	private void selectSecond(RateSecond second) {
		this.selectedSecond = second;
		this.selectedEvent = null;
		this.eventList.selected(-1);
		this.detailList.scroll(0);
		this.detail();
		this.onSelect.run();
	}

	private void detail() {
		if (this.selectedEvent != null) {
			this.detail = this.selectedEvent.culprits();
			this.graph.selected(this.selectedEvent.start() - PacketRate.CONTEXT_MS, this.selectedEvent.end() + PacketRate.CONTEXT_MS);
		} else if (this.selectedSecond != null) {
			this.detail = PacketRateUtil.culprits(this.seconds, this.selectedSecond.start(), this.selectedSecond.start() + 1000L, 0);
			this.graph.selected(this.selectedSecond.start(), this.selectedSecond.start() + 1000L);
		} else {
			this.detail = List.of();
			this.graph.selected(-1, -1);
		}
		this.detailList.count(this.detail.size());
	}

	private void paintEvent(Canvas canvas, int index, int x, int y, int width, boolean hovered) {
		if (hovered) {
			this.hoveredEvent = index;
		} else if (this.hoveredEvent == index) {
			this.hoveredEvent = -1;
		}
		LagEvent event = this.events.get(this.events.size() - 1 - index);
		int textY = y + 2;
		DrawUtil.rect(canvas, x - 2, y, STRIP, LINE, event.kind().color());
		DrawUtil.text(canvas, TIME.format(Instant.ofEpochMilli(event.start())), x + 2, textY, Theme.FAINT);
		int kindX = x + 2 + TIME_WIDTH;
		DrawUtil.textClipped(canvas, this.text.name(event), kindX, textY, KIND_WIDTH - Theme.GAP, event.kind().color());
		int valueX = kindX + KIND_WIDTH;
		DrawUtil.textClipped(canvas, PacketRateUtil.value(event), valueX, textY, VALUE_WIDTH - Theme.GAP, Theme.TEXT);
		int causeX = valueX + VALUE_WIDTH;
		DrawUtil.textClipped(canvas, this.text.cause(event), causeX, textY, x + width - causeX, Theme.LABEL);
	}

	private List<Text> eventTooltip() {
		if (this.hoveredEvent < 0 || this.hoveredEvent >= this.events.size()) {
			return List.of();
		}
		LagEvent event = this.events.get(this.events.size() - 1 - this.hoveredEvent);
		return List.of(this.text.name(event).withStyle(Style.EMPTY.withColor(Formatting.WHITE)), this.text.description(event), this.ctx.tr("lag.cause.line", this.text.cause(event)).withStyle(Style.EMPTY.withColor(Formatting.AQUA)), this.text.hint(event).withStyle(Style.EMPTY.withColor(Formatting.GRAY)));
	}

	private void paintDetail(Canvas canvas, int index, int x, int y, int width, boolean hovered) {
		if (hovered) {
			this.hoveredDetail = index;
		} else if (this.hoveredDetail == index) {
			this.hoveredDetail = -1;
		}
		LagCulprit culprit = this.detail.get(index);
		int textY = y + 2;
		boolean unusual = PacketRateUtil.unusual(culprit);
		int countsX = x + width - COUNT_WIDTH * 4;
		DrawUtil.textClipped(canvas, PacketViewUtil.display(culprit.name()), x, textY, countsX - Theme.GAP - x, unusual ? Theme.RED : Theme.TEXT);
		this.count(canvas, culprit.incoming(), countsX + COUNT_WIDTH, textY, Theme.AQUA);
		this.count(canvas, culprit.outgoing(), countsX + COUNT_WIDTH * 2, textY, Theme.GOLD);
		DrawUtil.textRight(canvas, Text.literal(PacketRateUtil.usual(culprit)), countsX + COUNT_WIDTH * 3, textY, Theme.FAINT);
		DrawUtil.textRight(canvas, Text.literal(PacketRateUtil.ratio(culprit)), x + width, textY, unusual ? Theme.RED : Theme.FAINT);
	}

	private void count(Canvas canvas, int value, int right, int y, int color) {
		DrawUtil.textRight(canvas, Text.literal(value == 0 ? "-" : PacketRateUtil.count(value)), right, y, value == 0 ? Theme.DIM : color);
	}

	private List<Text> detailTooltip() {
		if (this.hoveredDetail < 0 || this.hoveredDetail >= this.detail.size()) {
			return List.of();
		}
		LagCulprit culprit = this.detail.get(this.hoveredDetail);
		Text usual = culprit.known() ? this.ctx.tr("rate.detail.usual_hint", PacketRateUtil.usual(culprit)) : this.ctx.tr("rate.detail.usual_unknown");
		return List.of(Text.literal(culprit.name()), this.ctx.tr("rate.graph.counts", culprit.total(), culprit.incoming(), culprit.outgoing()), usual.withStyle(Style.EMPTY.withColor(Formatting.GRAY)));
	}

	@Override
	protected void renderBackground(Canvas canvas, int mouseX, int mouseY, float delta) {
		this.renderTiles(canvas);
		DrawUtil.well(canvas, this.eventList.x(), this.eventList.y() - LINE, this.eventList.width(), LINE);
		int x = this.eventList.contentX() + 2;
		int y = this.eventList.y() - LINE + 2;
		DrawUtil.text(canvas, this.ctx.tr("rate.column.time"), x + 2, y, Theme.LABEL);
		DrawUtil.text(canvas, this.ctx.tr("rate.column.lag"), x + 2 + TIME_WIDTH, y, Theme.LABEL);
		DrawUtil.text(canvas, this.ctx.tr("rate.column.cause"), x + 2 + TIME_WIDTH + KIND_WIDTH + VALUE_WIDTH, y, Theme.LABEL);
		this.renderDetail(canvas);
		if (this.seconds.isEmpty()) {
			DrawUtil.textCentered(canvas, this.ctx.tr("rate.empty"), this.graph.x() + this.graph.width() / 2, this.graph.y() + this.graph.height() / 2 - 4, Theme.FAINT);
		}
		if (this.events.isEmpty()) {
			int centerX = this.eventList.x() + this.eventList.width() / 2;
			int centerY = this.eventList.y() + this.eventList.height() / 2;
			DrawUtil.textCentered(canvas, this.ctx.tr("lag.empty"), centerX, centerY - 9, Theme.FAINT);
			DrawUtil.textCentered(canvas, this.ctx.tr("lag.empty.hint"), centerX, centerY + 2, Theme.DIM);
		}
	}

	private void renderTiles(Canvas canvas) {
		int tileWidth = (this.width - Theme.GAP * (TILES - 1)) / TILES;
		RateSummary summary = this.summary;
		LagEvent last = this.events.isEmpty() ? null : this.events.get(this.events.size() - 1);
		this.tile(canvas, 0, tileWidth, this.ctx.tr("rate.tile.second"), PacketRateUtil.count(summary.second()), Theme.TEXT, this.ctx.tr("rate.tile.second.sub", PacketRateUtil.count(summary.secondIn()), PacketRateUtil.count(summary.secondOut())));
		this.tile(canvas, 1, tileWidth, this.ctx.tr("rate.tile.minute"), PacketRateUtil.count(summary.minute()), Theme.TEXT, this.ctx.tr("rate.tile.minute.sub", PacketRateUtil.count(summary.minuteIn()), PacketRateUtil.count(summary.minuteOut())));
		this.tile(canvas, 2, tileWidth, this.ctx.tr("rate.tile.peak"), PacketRateUtil.count(summary.peak()), Theme.TEXT, summary.peak() == 0 ? Text.EMPTY : this.ctx.tr("rate.tile.peak.sub", TIME.format(Instant.ofEpochMilli(summary.peakTime()))));
		this.tile(canvas, 3, tileWidth, this.ctx.tr("rate.tile.tps"), PacketRateUtil.tps(summary.tps()), this.tpsColor(summary.tps()), this.ctx.tr("rate.tile.tps.sub"));
		this.tile(canvas, 4, tileWidth, this.ctx.tr("rate.tile.lag"), String.valueOf(this.events.size()), this.events.isEmpty() ? Theme.GREEN : last.kind().color(), last == null ? this.ctx.tr("rate.tile.lag.none") : this.ctx.tr("rate.tile.lag.last", TIME.format(Instant.ofEpochMilli(last.start()))));
	}

	private int tpsColor(float tps) {
		if (tps < 0) {
			return Theme.FAINT;
		}
		return tps >= TPS_GOOD ? Theme.GREEN : tps >= TPS_FAIR ? Theme.YELLOW : Theme.RED;
	}

	private void tile(Canvas canvas, int index, int tileWidth, Text label, String value, int color, Text sub) {
		int tileX = this.x + index * (tileWidth + Theme.GAP);
		if (index == TILES - 1) {
			tileWidth = this.right() - tileX;
		}
		DrawUtil.well(canvas, tileX, this.y, tileWidth, TILE_HEIGHT);
		DrawUtil.textClipped(canvas, label, tileX + 4, this.y + 3, tileWidth - 8, Theme.LABEL);
		Text big = Text.literal(value);
		big = big.withStyle(big.style().withBold(true));
		int valueWidth = DrawUtil.textClipped(canvas, big, tileX + 4, this.y + 13, tileWidth - 8, color);
		int subX = tileX + 4 + valueWidth + Theme.GAP;
		if (canvas.textWidth(sub) <= tileX + tileWidth - 4 - subX) {
			DrawUtil.text(canvas, sub, subX, this.y + 13, Theme.FAINT);
		}
	}

	private void renderDetail(Canvas canvas) {
		int x = this.detailList.x() - 2;
		int width = this.right() - x;
		int top = this.eventList.y() - LINE;
		DrawUtil.well(canvas, x, top, width, this.bottom() - top);
		if (this.selectedEvent == null && this.selectedSecond == null) {
			DrawUtil.textCentered(canvas, this.ctx.tr("rate.detail.hint"), x + width / 2, top + (this.bottom() - top) / 2 - 4, Theme.FAINT);
			return;
		}
		Text title;
		Text line;
		int color;
		if (this.selectedEvent != null) {
			title = this.ctx.tr("rate.detail.event", this.text.name(this.selectedEvent), TIME.format(Instant.ofEpochMilli(this.selectedEvent.start())));
			line = this.text.description(this.selectedEvent);
			color = this.selectedEvent.kind().color();
		} else {
			title = this.ctx.tr("rate.detail.second", TIME.format(Instant.ofEpochMilli(this.selectedSecond.start())));
			line = this.ctx.tr("rate.graph.counts", this.selectedSecond.total(), this.selectedSecond.incoming(), this.selectedSecond.outgoing());
			color = Theme.LABEL;
		}
		DrawUtil.textClipped(canvas, title.withStyle(title.style().withBold(true)), x + 4, top + 4, width - 8, Theme.TEXT);
		DrawUtil.textClipped(canvas, line, x + 4, top + 15, width - 8, color);
		int columnsY = top + 27;
		int right = this.detailList.contentX() + 2 + this.detailList.contentWidth() - 4;
		int countsX = right - COUNT_WIDTH * 4;
		DrawUtil.text(canvas, this.ctx.tr(this.selectedEvent != null ? "rate.column.around" : "rate.column.type"), x + 4, columnsY, Theme.LABEL);
		DrawUtil.textRight(canvas, this.ctx.tr("rate.column.in"), countsX + COUNT_WIDTH, columnsY, Theme.LABEL);
		DrawUtil.textRight(canvas, this.ctx.tr("rate.column.out"), countsX + COUNT_WIDTH * 2, columnsY, Theme.LABEL);
		DrawUtil.textRight(canvas, this.ctx.tr("rate.column.usual"), countsX + COUNT_WIDTH * 3, columnsY, Theme.LABEL);
		DrawUtil.textRight(canvas, this.ctx.tr("rate.column.ratio"), right, columnsY, Theme.LABEL);
		DrawUtil.rect(canvas, x + 1, top + DETAIL_HEADER - 3, width - 2, 1, Theme.SEPARATOR_LIGHT);
		if (this.detail.isEmpty()) {
			DrawUtil.text(canvas, this.ctx.tr(this.selectedEvent != null && !this.selectedEvent.settled() ? "lag.cause.pending" : "rate.detail.empty"), x + 4, top + DETAIL_HEADER + 2, Theme.FAINT);
		}
	}
}
