package com.nick22985.packettools.channels;

import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.ChannelMessage;
import com.nick22985.lib.platform.ChannelService;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.PanelScreen;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.LineList;
import com.nick22985.lib.ui.widget.Segmented;
import com.nick22985.lib.ui.widget.TextArea;
import com.nick22985.lib.ui.widget.TextField;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.HexUtil;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class ChannelsScreen extends PanelScreen {
	private static final int TAB_CHANNELS = 0;
	private static final int TAB_LOG = 1;
	private static final int LINE = 11;
	private static final int TIME_WIDTH = 66;
	private static final int DIRECTION_WIDTH = 28;
	private static final int SIZE_WIDTH = 56;
	private static final int FLAG_WIDTH = 40;
	private static final int COUNT_WIDTH = 40;
	private static final int REFRESH_TICKS = 20;
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneId.systemDefault());

	private final ModuleContext ctx;
	private final ChannelLog log;
	private int tab = TAB_LOG;
	private boolean hex;
	private String filter = "";
	private List<ChannelMessage> messages = List.of();
	private List<ChannelEntry> entries = List.of();
	private ChannelMessage selected;
	private long seen = -1;
	private int ticks;
	private LineList list;
	private TextArea detail;
	private int headerY;
	private int detailY;

	public ChannelsScreen(ModuleContext ctx, ChannelLog log) {
		super(ctx.tr("title"));
		this.ctx = ctx;
		this.log = log;
	}

	@Override
	protected Text subtitle() {
		return this.ctx.tr(this.log.paused() ? "subtitle.paused" : "subtitle", this.log.size(), this.entries.size());
	}

	@Override
	protected void buildPanel() {
		Segmented tabs = new Segmented(List.of(this.ctx.tr("tab.channels"), this.ctx.tr("tab.log")), this.tab, index -> {
			this.tab = index;
			this.rebuild();
		});
		int tabsWidth = tabs.preferredWidth(this.host());
		this.add(tabs).bounds(this.bodyX, this.bodyY, tabsWidth, Theme.BUTTON_HEIGHT);
		TextField search = new TextField(this.filter).placeholder(this.ctx.tr("filter")).onChange(value -> {
			this.filter = value;
			this.refresh();
		});
		this.add(search).bounds(this.bodyX + tabsWidth + Theme.GAP, this.bodyY, this.bodyWidth - tabsWidth - Theme.GAP, Theme.FIELD_HEIGHT);
		this.headerY = this.bodyY + Theme.FIELD_HEIGHT + Theme.GAP;
		int listY = this.headerY + LINE;
		int bottom = this.bodyY + this.bodyHeight;
		this.list = this.add(new LineList(LINE));
		this.detail = null;
		if (this.tab == TAB_LOG) {
			int listHeight = (bottom - listY) * 3 / 5;
			this.list.bounds(this.bodyX, listY, this.bodyWidth, listHeight);
			this.list.follow(true).painter(this::paintMessage).onSelect(index -> {
				this.selected = this.messages.get(index);
				this.showDetail();
			});
			this.detailY = listY + listHeight + Theme.GAP;
			Segmented view = new Segmented(List.of(this.ctx.tr("view.text"), this.ctx.tr("view.hex")), this.hex ? 1 : 0, index -> {
				this.hex = index == 1;
				this.showDetail();
			});
			int viewWidth = view.preferredWidth(this.host());
			this.add(view).bounds(this.bodyX + this.bodyWidth - viewWidth, this.detailY, viewWidth, Theme.BUTTON_HEIGHT);
			int areaY = this.detailY + Theme.BUTTON_HEIGHT + Theme.GAP;
			this.detail = this.add(new TextArea());
			this.detail.editable(false);
			this.detail.bounds(this.bodyX, areaY, this.bodyWidth, bottom - areaY);
		} else {
			this.list.bounds(this.bodyX, listY, this.bodyWidth, bottom - listY);
			this.list.painter(this::paintEntry).onSelect(index -> {
				this.filter = this.entries.get(index).channel();
				this.selected = null;
				this.tab = TAB_LOG;
				this.rebuild();
			});
		}
		this.doneButton();
		this.footerButton(this.ctx.tr("copy"), this::copy);
		this.footerButton(this.ctx.tr("clear"), () -> {
			this.log.clear();
			this.selected = null;
			this.refresh();
		});
		Button pause = this.footerButton(this.pauseLabel(), null);
		pause.onPress(pressed -> {
			this.log.paused(!this.log.paused());
			pressed.label(this.pauseLabel());
		});
		this.refresh();
		this.list.scrollToBottom();
		this.showDetail();
	}

	private Text pauseLabel() {
		return this.ctx.tr(this.log.paused() ? "resume" : "pause");
	}

	@Override
	protected void onTick() {
		this.ticks++;
		if (this.log.version() != this.seen || this.ticks % REFRESH_TICKS == 0) {
			this.refresh();
		}
	}

	private void refresh() {
		this.seen = this.log.version();
		String needle = this.filter.trim().toLowerCase(Locale.ROOT);
		ChannelService channels = this.ctx.client().channels();
		List<ChannelEntry> entries = new ArrayList<>();
		for (ChannelEntry entry : this.log.entries(channels.serverChannels(), channels.clientChannels())) {
			if (entry.channel().toLowerCase(Locale.ROOT).contains(needle)) {
				entries.add(entry);
			}
		}
		this.entries = entries;
		List<ChannelMessage> messages = new ArrayList<>();
		int selectedIndex = -1;
		for (ChannelMessage message : this.log.messages()) {
			if (message.channel().toLowerCase(Locale.ROOT).contains(needle)) {
				if (message == this.selected) {
					selectedIndex = messages.size();
				}
				messages.add(message);
			}
		}
		this.messages = messages;
		if (this.selected != null && selectedIndex < 0) {
			this.selected = null;
			this.showDetail();
		}
		if (this.list != null) {
			this.list.count(this.tab == TAB_LOG ? messages.size() : entries.size());
			this.list.selected(this.tab == TAB_LOG ? selectedIndex : -1);
		}
	}

	private void showDetail() {
		if (this.detail == null) {
			return;
		}
		ChannelMessage message = this.selected;
		if (message == null || !message.captured()) {
			this.detail.value("");
			this.detail.placeholder(this.ctx.tr(message == null ? "detail.none" : "detail.unknown"));
			return;
		}
		this.detail.value(this.hex ? HexUtil.dump(message.data()) : HexUtil.text(message.data()));
	}

	private void paintMessage(Canvas canvas, int index, int x, int y, int width, boolean hovered) {
		ChannelMessage message = this.messages.get(index);
		int textY = y + 2;
		DrawUtil.text(canvas, TIME.format(Instant.ofEpochMilli(message.time())), x, textY, Theme.FAINT);
		DrawUtil.text(canvas, this.direction(message), x + TIME_WIDTH, textY, message.incoming() ? Theme.AQUA : Theme.GOLD);
		int channelX = x + TIME_WIDTH + DIRECTION_WIDTH;
		DrawUtil.textClipped(canvas, message.channel(), channelX, textY, width - (channelX - x) - SIZE_WIDTH - Theme.GAP, Theme.TEXT);
		DrawUtil.textRight(canvas, this.size(message), x + width, textY, message.captured() ? Theme.LABEL : Theme.FAINT);
	}

	private void paintEntry(Canvas canvas, int index, int x, int y, int width, boolean hovered) {
		ChannelEntry entry = this.entries.get(index);
		int textY = y + 2;
		int columns = FLAG_WIDTH * 2 + COUNT_WIDTH * 2 + SIZE_WIDTH;
		DrawUtil.textClipped(canvas, entry.channel(), x, textY, width - columns - Theme.GAP, entry.stats().incoming() + entry.stats().outgoing() > 0 ? Theme.TEXT : Theme.LABEL);
		int right = x + width - columns;
		this.flag(canvas, entry.server(), right + FLAG_WIDTH / 2, y);
		this.flag(canvas, entry.client(), right + FLAG_WIDTH + FLAG_WIDTH / 2, y);
		right += FLAG_WIDTH * 2;
		DrawUtil.textRight(canvas, Text.literal(String.valueOf(entry.stats().incoming())), right + COUNT_WIDTH, textY, Theme.AQUA);
		DrawUtil.textRight(canvas, Text.literal(String.valueOf(entry.stats().outgoing())), right + COUNT_WIDTH * 2, textY, Theme.GOLD);
		DrawUtil.textRight(canvas, this.ctx.tr("size", entry.stats().bytes()), right + COUNT_WIDTH * 2 + SIZE_WIDTH, textY, Theme.LABEL);
	}

	private void flag(Canvas canvas, boolean on, int centerX, int y) {
		if (on) {
			DrawUtil.rect(canvas, centerX - 2, y + 3, 5, 5, Theme.GREEN);
		} else {
			DrawUtil.rect(canvas, centerX - 2, y + 5, 5, 1, Theme.DIM);
		}
	}

	private Text direction(ChannelMessage message) {
		return this.ctx.tr(message.incoming() ? "in" : "out");
	}

	private Text size(ChannelMessage message) {
		return message.size() < 0 ? this.ctx.tr("size.unknown") : this.ctx.tr("size", message.size());
	}

	@Override
	protected void renderPanelBackground(Canvas canvas, int mouseX, int mouseY, float delta) {
		super.renderPanelBackground(canvas, mouseX, mouseY, delta);
		int x = this.bodyX + 4 + 2;
		int width = this.bodyWidth - 8 - Theme.SCROLLBAR_WIDTH - 1 - 4;
		int y = this.headerY + 1;
		if (this.tab == TAB_LOG) {
			DrawUtil.text(canvas, this.ctx.tr("column.time"), x, y, Theme.LABEL);
			DrawUtil.text(canvas, this.ctx.tr("column.direction"), x + TIME_WIDTH, y, Theme.LABEL);
			DrawUtil.text(canvas, this.ctx.tr("column.channel"), x + TIME_WIDTH + DIRECTION_WIDTH, y, Theme.LABEL);
			DrawUtil.textRight(canvas, this.ctx.tr("column.size"), x + width, y, Theme.LABEL);
			this.renderDetailHeader(canvas);
		} else {
			int columns = FLAG_WIDTH * 2 + COUNT_WIDTH * 2 + SIZE_WIDTH;
			int right = x + width - columns;
			DrawUtil.text(canvas, this.ctx.tr("column.channel"), x, y, Theme.LABEL);
			this.textCentered(canvas, this.ctx.tr("column.server"), right + FLAG_WIDTH / 2, y);
			this.textCentered(canvas, this.ctx.tr("column.client"), right + FLAG_WIDTH + FLAG_WIDTH / 2, y);
			right += FLAG_WIDTH * 2;
			DrawUtil.textRight(canvas, this.ctx.tr("column.in"), right + COUNT_WIDTH, y, Theme.LABEL);
			DrawUtil.textRight(canvas, this.ctx.tr("column.out"), right + COUNT_WIDTH * 2, y, Theme.LABEL);
			DrawUtil.textRight(canvas, this.ctx.tr("column.bytes"), right + COUNT_WIDTH * 2 + SIZE_WIDTH, y, Theme.LABEL);
		}
		if (this.list != null && this.list.count() == 0) {
			DrawUtil.textCentered(canvas, this.ctx.tr(this.tab == TAB_LOG ? "empty.log" : "empty.channels"), this.list.x() + this.list.width() / 2, this.list.y() + this.list.height() / 2 - 4, Theme.FAINT);
		}
	}

	private void textCentered(Canvas canvas, Text text, int centerX, int y) {
		DrawUtil.textCentered(canvas, text, centerX, y, Theme.LABEL);
	}

	private void renderDetailHeader(Canvas canvas) {
		ChannelMessage message = this.selected;
		if (message == null) {
			return;
		}
		Text info = message.truncated()
			? this.ctx.tr("detail.truncated", message.channel(), this.direction(message), message.size(), message.data().length)
			: this.ctx.tr("detail", message.channel(), this.direction(message), this.size(message));
		DrawUtil.textClipped(canvas, info, this.bodyX + 1, this.detailY + 4, this.bodyWidth - 90, Theme.LABEL);
	}

	private void copy() {
		StringBuilder out = new StringBuilder();
		if (this.tab == TAB_LOG && this.selected != null) {
			out.append(this.line(this.selected));
			if (this.selected.captured()) {
				out.append("\n\n").append(this.hex ? HexUtil.dump(this.selected.data()) : HexUtil.text(this.selected.data()));
			}
		} else if (this.tab == TAB_LOG) {
			for (ChannelMessage message : this.messages) {
				out.append(this.line(message)).append('\n');
			}
		} else {
			for (ChannelEntry entry : this.entries) {
				out.append(entry.channel()).append('\t').append(entry.server() ? "server" : "-").append('\t').append(entry.client() ? "client" : "-")
					.append('\t').append(entry.stats().incoming()).append('\t').append(entry.stats().outgoing()).append('\t').append(entry.stats().bytes()).append('\n');
			}
		}
		this.ctx.client().system().setClipboard(out.toString().strip());
		this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr("copied"));
	}

	private String line(ChannelMessage message) {
		return TIME.format(Instant.ofEpochMilli(message.time())) + " " + (message.incoming() ? "IN " : "OUT") + " " + message.channel() + " " + (message.size() < 0 ? "?" : message.size() + " B");
	}
}
