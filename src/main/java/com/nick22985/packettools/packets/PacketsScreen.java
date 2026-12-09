package com.nick22985.packettools.packets;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.PacketField;
import com.nick22985.lib.platform.PacketMessage;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.PanelScreen;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.Checkbox;
import com.nick22985.lib.ui.widget.LineList;
import com.nick22985.lib.ui.widget.MenuOption;
import com.nick22985.lib.ui.widget.Segmented;
import com.nick22985.lib.ui.widget.TextField;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.ModalUtil;
import com.nick22985.lib.util.PacketFieldUtil;
import com.nick22985.lib.util.WidgetSizeUtil;
import com.nick22985.packettools.packets.util.PacketLogFileUtil;
import com.nick22985.packettools.packets.rate.LagEvent;
import com.nick22985.packettools.packets.rate.PacketAgentReport;
import com.nick22985.packettools.packets.rate.PacketRate;
import com.nick22985.packettools.packets.rate.RateView;
import com.nick22985.packettools.packets.util.PacketViewUtil;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class PacketsScreen extends PanelScreen {
	public static final int TAB_RATE = 2;
	private static final int TAB_LOG = 0;
	private static final int TAB_TYPES = 1;
	private static final int RATE_REFRESH_TICKS = 10;
	private static final int LINE = 11;
	private static final int STRIP = 2;
	private static final int TIME_WIDTH = 50;
	private static final int TOGGLE_PADDING = 12;
	private static final int DETAIL_HEADER = 30;
	private static final int FIELD_INDENT = 6;
	private static final int FIELD_NAME_MIN = 70;
	private static final int BOX = 8;
	private static final int TYPE_INDENT = 12;
	private static final int COUNT_WIDTH = 36;
	private static final int BAR_WIDTH = 90;
	private static final int FLOOD = 500;
	private static final int CHIP = 0x50FFAA00;
	private static final int BAR_TRACK = 0x30FFFFFF;
	private static final int TYPE_FILTER_WIDTH = 140;
	private static final int REFRESH_TICKS = 20;
	private static final int TOOLTIP_VALUE = 80;
	private static final int BUNDLE_INDENT = 8;
	private static final int BRACKET = 0xA0FF55FF;
	private static final String PART_INDENT = "  ";
	private static final String NONE = "-";
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("mm:ss.SSS").withZone(ZoneId.systemDefault());
	private static final DateTimeFormatter SAVED_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
	private static final DateTimeFormatter FULL_TIME = DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneId.systemDefault());

	private final ModuleContext ctx;
	private final PacketSettings settings;
	private final PacketLog live;
	private final PacketLogStore store;
	private final PacketAgentReport agent;
	private final PacketRate liveRate;
	private PacketLog log;
	private PacketRate rate;
	private RateView rateView;
	private Button showInLog;
	private long seenRate = -1;
	private Text source;
	private String sourceName;
	private String server;
	private Set<String> viewHidden = Set.of();
	private List<PacketMessage> shown = List.of();
	private int tab = TAB_LOG;
	private String filter = "";
	private boolean incoming = true;
	private boolean outgoing = true;
	private boolean repeats = true;
	private List<PacketRow> rows = List.of();
	private List<PacketEntry> entries = List.of();
	private List<TypeRow> types = List.of();
	private List<FieldRow> fields = List.of();
	private PacketMessage selected;
	private int hoveredField = -1;
	private long seen = -1;
	private int ticks;
	private LineList list;
	private LineList fieldList;
	private int contentY;
	private int listWidth;
	private int statusX;

	public PacketsScreen(ModuleContext ctx, PacketSettings settings, PacketLog live, PacketRate rate, PacketLogStore store) {
		super(ctx.tr("title"));
		this.ctx = ctx;
		this.settings = settings;
		this.live = live;
		this.log = live;
		this.liveRate = rate;
		this.rate = rate;
		this.store = store;
		this.agent = new PacketAgentReport(ctx);
	}

	public void tab(int tab) {
		this.tab = tab;
		if (this.built()) {
			this.rebuild();
		}
	}

	public int tab() {
		return this.tab;
	}

	public PacketRate rate() {
		return this.rate;
	}

	@Override
	protected Text subtitle() {
		if (this.source != null) {
			return this.ctx.tr("subtitle.file", this.source, this.log.size(), this.log.types());
		}
		return this.ctx.tr("subtitle", this.log.size(), this.log.types());
	}

	public boolean viewing() {
		return this.source != null;
	}

	public PacketLog log() {
		return this.log;
	}

	public void view(Text source, String name, SavedLog saved) {
		PacketLog view = new PacketLog(this.settings.hidden());
		view.load(saved);
		this.log = view;
		PacketRate rate = new PacketRate(false);
		rate.load(saved.seconds(), saved.lag());
		this.rate = rate;
		this.source = source;
		this.sourceName = name;
		this.server = saved.server();
		this.viewHidden = this.settings.hidden();
		this.select(null);
		this.seen = -1;
		this.rebuild();
	}

	public void live() {
		this.log = this.live;
		this.rate = this.liveRate;
		this.source = null;
		this.sourceName = null;
		this.server = null;
		this.select(null);
		this.seen = -1;
		this.rebuild();
	}

	@Override
	protected int headerRight() {
		return this.width - Theme.PAD - this.host().textWidth(this.recordingLabel()) - BOX - Theme.GAP * 2;
	}

	private Text recordingLabel() {
		if (this.source != null) {
			return this.ctx.tr("viewing");
		}
		return this.ctx.tr(this.log.paused() && this.tab != TAB_RATE ? "paused" : "recording");
	}

	@Override
	protected void buildPanel() {
		Segmented tabs = new Segmented(List.of(this.ctx.tr("tab.log"), this.ctx.tr("tab.types"), this.ctx.tr("tab.rate")), this.tab, index -> {
			this.tab = index;
			this.rebuild();
		});
		int tabsWidth = tabs.preferredWidth(this.host());
		this.add(tabs).bounds(this.bodyX, this.bodyY, tabsWidth, Theme.BUTTON_HEIGHT);
		this.contentY = this.bodyY + Theme.FIELD_HEIGHT + Theme.GAP;
		int filterX = this.bodyX + tabsWidth + Theme.GAP;
		this.hoveredField = -1;
		this.fieldList = null;
		this.rateView = null;
		this.showInLog = null;
		if (this.tab == TAB_LOG) {
			this.buildLog(filterX);
		} else if (this.tab == TAB_TYPES) {
			this.buildTypes(filterX);
		} else {
			this.buildRate();
		}
		this.refresh();
		if (this.tab == TAB_LOG) {
			this.list.scrollToBottom();
		}
	}

	private void buildLog(int filterX) {
		Text groupLabel = this.ctx.tr("group");
		int groupWidth = WidgetSizeUtil.checkboxWidth(this.host(), groupLabel);
		Text inLabel = this.ctx.tr("in");
		Text outLabel = this.ctx.tr("out");
		int inWidth = this.host().textWidth(inLabel) + TOGGLE_PADDING;
		int outWidth = this.host().textWidth(outLabel) + TOGGLE_PADDING;
		int right = this.bodyX + this.bodyWidth;
		int groupX = right - groupWidth;
		int outX = groupX - Theme.GAP * 2 - outWidth;
		int inX = outX - 2 - inWidth;
		this.add(this.filterField("filter")).bounds(filterX, this.bodyY, inX - Theme.GAP - filterX, Theme.FIELD_HEIGHT);
		Button in = this.add(new Button(inLabel, (Runnable) null)).labelColor(this.incoming ? Theme.AQUA : Theme.DIM);
		in.onPress(pressed -> {
			this.incoming = !this.incoming;
			pressed.labelColor(this.incoming ? Theme.AQUA : Theme.DIM);
			this.refresh();
		});
		in.bounds(inX, this.bodyY, inWidth, Theme.BUTTON_HEIGHT);
		in.tooltip(this.ctx.tr("in.hint"));
		Button out = this.add(new Button(outLabel, (Runnable) null)).labelColor(this.outgoing ? Theme.GOLD : Theme.DIM);
		out.onPress(pressed -> {
			this.outgoing = !this.outgoing;
			pressed.labelColor(this.outgoing ? Theme.GOLD : Theme.DIM);
			this.refresh();
		});
		out.bounds(outX, this.bodyY, outWidth, Theme.BUTTON_HEIGHT);
		out.tooltip(this.ctx.tr("out.hint"));
		Checkbox group = new Checkbox(groupLabel, this.repeats, checked -> {
			this.repeats = checked;
			this.refresh();
		});
		group.tooltip(this.ctx.tr("group.hint"));
		this.add(group).bounds(groupX, this.bodyY, groupWidth, Theme.BUTTON_HEIGHT);

		int bottom = this.bodyY + this.bodyHeight;
		this.listWidth = this.bodyWidth * 58 / 100;
		this.list = this.add(new LineList(LINE));
		this.list.bounds(this.bodyX, this.contentY + LINE, this.listWidth, bottom - this.contentY - LINE);
		this.list.follow(true).painter(this::paintRow).onSelect(index -> this.select(this.rows.get(index).message()));
		int detailX = this.bodyX + this.listWidth + Theme.GAP;
		int detailWidth = this.bodyWidth - this.listWidth - Theme.GAP;
		this.fieldList = this.add(new LineList(LINE));
		this.fieldList.framed(false);
		this.fieldList.bounds(detailX + 2, this.contentY + DETAIL_HEADER, detailWidth - 3, bottom - this.contentY - DETAIL_HEADER - 1);
		this.fieldList.painter(this::paintField).onSelect(this::copyField);
		this.fieldList.tooltip(this::fieldTooltip);
		this.fieldList.count(this.fields.size());

		this.doneButton();
		this.fileButton();
		if (this.source != null) {
			this.footerButton(this.ctx.tr("live"), this::live).tooltip(this.ctx.tr("live.hint"));
			return;
		}
		this.footerButton(this.ctx.tr("clear"), () -> {
			this.log.clear();
			this.select(null);
			this.refresh();
		});
		Button pause = this.footerButton(this.pauseLabel(), null);
		pause.onPress(pressed -> {
			this.log.paused(!this.log.paused());
			pressed.label(this.pauseLabel());
		});
	}

	private void fileButton() {
		Button file = this.footerButton(this.ctx.tr("file"), null);
		file.onPress(this::openFile);
	}

	private void openFile(Button anchor) {
		List<MenuOption> options = new ArrayList<>();
		options.add(MenuOption.of(this.ctx.tr("save"), this::save));
		options.add(MenuOption.of(this.ctx.tr("open"), this::openSaved));
		options.add(MenuOption.of(this.ctx.tr("import"), this::importClipboard));
		options.add(MenuOption.separator());
		options.add(MenuOption.of(this.ctx.tr(this.selected == null ? "copy.text" : "copy.text.one"), this::copy));
		options.add(MenuOption.of(this.ctx.tr(this.selected == null ? "copy.json" : "copy.json.one"), this::copyJson));
		options.add(MenuOption.of(this.ctx.tr("export.text"), this::exportText));
		options.add(MenuOption.separator());
		options.add(MenuOption.of(this.ctx.tr("copy.agent"), this::copyAgent).tooltip(this.ctx.tr("agent.tooltip")));
		options.add(MenuOption.of(this.ctx.tr("export.agent"), this::exportAgent).tooltip(this.ctx.tr("agent.tooltip")));
		options.add(MenuOption.separator());
		options.add(MenuOption.of(this.ctx.tr("folder"), this::openFolder));
		ModalUtil.popover(anchor, options);
	}

	private String server() {
		return this.source != null ? this.server : this.ctx.client().world().serverAddress();
	}

	private String defaultName() {
		return this.sourceName != null ? this.sourceName : PacketLogFileUtil.fileName(this.server(), System.currentTimeMillis());
	}

	private void save() {
		ModalUtil.input(this, this.ctx.tr("save.title"), this.defaultName(), value -> PacketLogFileUtil.clean(value).isEmpty() ? this.ctx.tr("save.empty") : null, value -> {
			try {
				String file = this.store.save(value, this.log.snapshot(this.server(), System.currentTimeMillis(), this.rate));
				this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr("saved", file));
			} catch (IOException e) {
				ModalUtil.error(this, this.ctx.tr("error.title"), Text.literal(String.valueOf(e.getMessage())));
			}
		});
	}

	private void openSaved() {
		List<String> names = this.store.list();
		if (names.isEmpty()) {
			ModalUtil.notice(this, this.ctx.tr("open.title"), this.ctx.tr("open.empty"));
			return;
		}
		ModalUtil.pick(this, this.ctx.tr("open.title"), names, Text::literal, name -> SAVED_TIME.format(Instant.ofEpochMilli(this.store.modified(name))), name -> {
			try {
				this.view(Text.literal(name), name, this.store.load(name));
			} catch (IOException | JsonException e) {
				ModalUtil.error(this, this.ctx.tr("open.failed"), Text.literal(String.valueOf(e.getMessage())));
			}
		});
	}

	private void importClipboard() {
		String clipboard = this.ctx.client().system().clipboard();
		try {
			this.view(this.ctx.tr("clipboard"), null, PacketLogFileUtil.read(clipboard == null ? "" : clipboard));
		} catch (JsonException e) {
			ModalUtil.error(this, this.ctx.tr("import.failed"), Text.literal(String.valueOf(e.getMessage())));
		}
	}

	private void copyJson() {
		List<PacketMessage> messages = this.selected != null ? List.of(this.selected) : this.shown;
		SavedLog log = new SavedLog(this.server(), System.currentTimeMillis(), messages, PacketLogFileUtil.count(messages));
		this.ctx.client().system().setClipboard(PacketLogFileUtil.write(log));
		this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr("copied"));
	}

	private void exportText() {
		try {
			Path path = this.store.exportText(this.defaultName(), this.log.snapshot(this.server(), System.currentTimeMillis(), this.rate));
			this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr("exported", path.getFileName().toString()));
			this.ctx.client().system().openFile(path);
		} catch (IOException e) {
			ModalUtil.error(this, this.ctx.tr("error.title"), Text.literal(String.valueOf(e.getMessage())));
		}
	}

	public String agentReport() {
		LagEvent focus = this.tab == TAB_RATE && this.rateView != null ? this.rateView.selectedEvent() : null;
		return this.agent.build(this.log.snapshot(this.server(), System.currentTimeMillis(), this.rate), focus);
	}

	private void copyAgent() {
		this.ctx.client().system().setClipboard(this.agentReport().strip());
		this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr("copied.agent"));
	}

	private void exportAgent() {
		try {
			Path path = this.store.exportAgent(this.defaultName(), this.agentReport());
			this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr("exported", path.getFileName().toString()));
			this.ctx.client().system().openFile(path);
		} catch (IOException e) {
			ModalUtil.error(this, this.ctx.tr("error.title"), Text.literal(String.valueOf(e.getMessage())));
		}
	}

	private void openFolder() {
		try {
			Files.createDirectories(this.store.root());
			this.ctx.client().system().openFile(this.store.root());
		} catch (IOException e) {
			ModalUtil.error(this, this.ctx.tr("error.title"), Text.literal(String.valueOf(e.getMessage())));
		}
	}

	@Override
	public boolean filesDropped(List<Path> paths) {
		for (Path path : paths) {
			String name = path.getFileName().toString();
			if (!name.endsWith(PacketLogStore.EXTENSION)) {
				continue;
			}
			try {
				String base = name.substring(0, name.length() - PacketLogStore.EXTENSION.length());
				this.view(Text.literal(base), base, this.store.read(path));
			} catch (IOException | JsonException e) {
				ModalUtil.error(this, this.ctx.tr("open.failed"), Text.literal(String.valueOf(e.getMessage())));
			}
			return true;
		}
		return false;
	}

	private void buildRate() {
		Text hudLabel = this.ctx.tr("rate.hud");
		int hudWidth = WidgetSizeUtil.checkboxWidth(this.host(), hudLabel);
		Checkbox hud = new Checkbox(hudLabel, this.settings.hud(), this.settings::hud);
		hud.tooltip(this.ctx.tr("rate.hud.hint"));
		this.add(hud).bounds(this.bodyX + this.bodyWidth - hudWidth, this.bodyY, hudWidth, Theme.BUTTON_HEIGHT);
		this.rateView = this.add(new RateView(this.ctx, this.rate));
		this.rateView.bounds(this.bodyX, this.contentY, this.bodyWidth, this.bodyY + this.bodyHeight - this.contentY);
		this.rateView.onSelect(() -> this.showInLog.enabled(this.rateView.range() != null));
		this.doneButton();
		this.fileButton();
		if (this.source != null) {
			this.footerButton(this.ctx.tr("live"), this::live).tooltip(this.ctx.tr("live.hint"));
		} else {
			this.footerButton(this.ctx.tr("clear"), () -> {
				this.rate.clear();
				this.rateView.rate(this.rate);
			}).tooltip(this.ctx.tr("rate.clear.hint"));
		}
		this.showInLog = this.footerButton(this.ctx.tr("rate.show_log"), () -> {
			long[] range = this.rateView.range();
			if (range != null) {
				this.showInLog(range[0], range[1]);
			}
		});
		this.showInLog.tooltip(this.ctx.tr("rate.show_log.hint"));
		this.showInLog.enabled(false);
	}

	public void showInLog(long from, long to) {
		this.filter = "";
		this.incoming = true;
		this.outgoing = true;
		this.tab = TAB_LOG;
		this.rebuild();
		int first = -1;
		for (int i = 0; i < this.rows.size(); i++) {
			long time = this.rows.get(i).message().time();
			if (time >= from && time < to) {
				first = i;
				break;
			}
		}
		if (first < 0) {
			this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr("rate.show_log.missing"));
			return;
		}
		this.list.selected(first);
		this.select(this.rows.get(first).message());
		this.list.scroll(Math.max(0, first * LINE - this.list.height() / 3));
	}

	private void buildTypes(int filterX) {
		this.add(this.filterField("filter.types")).bounds(filterX, this.bodyY, TYPE_FILTER_WIDTH, Theme.FIELD_HEIGHT);
		this.statusX = filterX + TYPE_FILTER_WIDTH + Theme.GAP * 2;
		int bottom = this.bodyY + this.bodyHeight;
		this.list = this.add(new LineList(LINE));
		this.list.bounds(this.bodyX, this.contentY + LINE, this.bodyWidth, bottom - this.contentY - LINE);
		this.list.painter(this::paintType).onSelect(this::toggleType);
		this.doneButton();
		this.fileButton();
		this.footerButton(this.ctx.tr("show_all"), this.settings::showAll);
		this.footerButton(this.ctx.tr("hide_noisy"), this.settings::hideNoisy);
	}

	private TextField filterField(String placeholder) {
		return new TextField(this.filter).placeholder(this.ctx.tr(placeholder)).onChange(value -> {
			this.filter = value;
			this.refresh();
		});
	}

	private Text pauseLabel() {
		return this.ctx.tr(this.log.paused() ? "resume" : "pause");
	}

	@Override
	protected void onTick() {
		this.ticks++;
		if (this.tab == TAB_RATE) {
			if (this.rate.version() != this.seenRate || this.ticks % RATE_REFRESH_TICKS == 0) {
				this.refresh();
			}
			return;
		}
		if (this.log.version() != this.seen || this.ticks % REFRESH_TICKS == 0) {
			this.refresh();
		}
	}

	private void refresh() {
		if (this.source != null) {
			Set<String> hidden = this.settings.hidden();
			if (!hidden.equals(this.viewHidden)) {
				this.viewHidden = hidden;
				this.log.hidden(hidden);
			}
		}
		if (this.tab == TAB_RATE) {
			this.seenRate = this.rate.version();
			this.rateView.refresh();
			return;
		}
		this.seen = this.log.version();
		String needle = this.filter.trim().toLowerCase(Locale.ROOT);
		List<PacketEntry> entries = new ArrayList<>();
		for (PacketEntry entry : this.log.entries()) {
			if (entry.name().toLowerCase(Locale.ROOT).contains(needle)) {
				entries.add(entry);
			}
		}
		this.entries = entries;
		this.types = PacketViewUtil.types(entries);
		if (this.tab == TAB_TYPES) {
			this.list.count(this.types.size());
			this.list.selected(-1);
			return;
		}
		List<PacketMessage> messages = new ArrayList<>();
		for (PacketMessage message : this.log.messages()) {
			if (message.incoming() ? !this.incoming : !this.outgoing) {
				continue;
			}
			if (this.source != null && this.viewHidden.contains(message.name())) {
				continue;
			}
			if (message.name().toLowerCase(Locale.ROOT).contains(needle) || PacketFieldUtil.contains(message.fields(), needle)) {
				messages.add(message);
			}
		}
		this.shown = messages;
		this.rows = PacketViewUtil.group(messages, this.repeats);
		int selectedIndex = -1;
		for (int i = 0; i < this.rows.size(); i++) {
			if (this.rows.get(i).message() == this.selected) {
				selectedIndex = i;
			}
		}
		this.list.count(this.rows.size());
		this.list.selected(selectedIndex);
	}

	private void select(PacketMessage message) {
		this.selected = message;
		this.fields = message == null ? List.of() : PacketViewUtil.flatten(message.fields());
		this.hoveredField = -1;
		if (this.fieldList != null) {
			this.fieldList.count(this.fields.size());
			this.fieldList.scroll(0);
		}
	}

	private List<Text> fieldTooltip() {
		if (this.hoveredField < 0 || this.hoveredField >= this.fields.size()) {
			return List.of();
		}
		String value = this.fields.get(this.hoveredField).field().value();
		if (value.length() > TOOLTIP_VALUE) {
			value = value.substring(0, TOOLTIP_VALUE) + "...";
		}
		return List.of(Text.literal(value), this.ctx.tr("copy_value").withStyle(Style.EMPTY.withColor(Formatting.GRAY)));
	}

	private void copyField(int index) {
		this.fieldList.selected(-1);
		PacketField field = this.fields.get(index).field();
		this.ctx.client().system().setClipboard(PacketFieldUtil.text(field));
		this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr("copied_value", field.name()));
	}

	private void toggleType(int index) {
		this.list.selected(-1);
		TypeRow row = this.types.get(index);
		if (!row.group()) {
			this.settings.toggle(row.entry().name());
			return;
		}
		this.settings.hidden(PacketViewUtil.names(this.types, row.kind()), row.hidden() < row.total());
	}

	private void paintRow(Canvas canvas, int index, int x, int y, int width, boolean hovered) {
		PacketRow row = this.rows.get(index);
		PacketMessage message = row.message();
		int textY = y + 2;
		DrawUtil.rect(canvas, x - 2, y, STRIP, LINE, message.incoming() ? Theme.AQUA : Theme.GOLD);
		DrawUtil.text(canvas, TIME.format(Instant.ofEpochMilli(message.time())), x + 2, textY, Theme.FAINT);
		int nameX = x + 2 + TIME_WIDTH;
		int nameWidth = this.nameWidth(width);
		int chipWidth = 0;
		if (row.count() > 1) {
			String chip = "x" + row.count();
			chipWidth = canvas.textWidth(Text.literal(chip)) + 3;
			int chipX = nameX + nameWidth - Theme.GAP - chipWidth;
			DrawUtil.rect(canvas, chipX, y + 1, chipWidth, LINE - 2, CHIP);
			DrawUtil.text(canvas, chip, chipX + 2, textY, Theme.GOLD);
		}
		int indent = message.bundled() ? this.bracket(canvas, index, nameX, y) : 0;
		DrawUtil.textClipped(canvas, PacketViewUtil.display(message.name()), nameX + indent, textY, nameWidth - indent - Theme.GAP - chipWidth - (chipWidth > 0 ? 2 : 0), message.bundleHeader() ? Theme.LIGHT_PURPLE : Theme.TEXT);
		int summaryX = nameX + nameWidth;
		DrawUtil.textClipped(canvas, PacketViewUtil.summary(message), summaryX, textY, x + width - summaryX, Theme.LABEL);
	}

	private int bracket(Canvas canvas, int index, int x, int y) {
		int mid = y + LINE / 2;
		int top = PacketViewUtil.sameBundle(this.rows, index, index - 1) ? y : mid;
		int bottom = PacketViewUtil.sameBundle(this.rows, index, index + 1) ? y + LINE : mid + 1;
		DrawUtil.rect(canvas, x + 1, top, 1, bottom - top, BRACKET);
		DrawUtil.rect(canvas, x + 1, mid, BUNDLE_INDENT - 3, 1, BRACKET);
		return BUNDLE_INDENT;
	}

	private int nameWidth(int width) {
		return (width - 2 - TIME_WIDTH) * 58 / 100;
	}

	private void paintField(Canvas canvas, int index, int x, int y, int width, boolean hovered) {
		if (hovered) {
			this.hoveredField = index;
		} else if (this.hoveredField == index) {
			this.hoveredField = -1;
		}
		FieldRow row = this.fields.get(index);
		PacketField field = row.field();
		int textY = y + 2;
		int nameColumn = Math.max(FIELD_NAME_MIN, width * 2 / 5);
		int indent = row.depth() * FIELD_INDENT;
		DrawUtil.textClipped(canvas, field.name(), x + indent, textY, nameColumn - indent - Theme.GAP, row.depth() == 0 ? Theme.LABEL : Theme.FAINT);
		DrawUtil.textClipped(canvas, field.value(), x + nameColumn, textY, width - nameColumn, field.node() ? Theme.FAINT : Theme.FIELD_TEXT);
	}

	private void paintType(Canvas canvas, int index, int x, int y, int width, boolean hovered) {
		TypeRow row = this.types.get(index);
		int textY = y + 2;
		if (row.group()) {
			this.box(canvas, x, y, row.hidden() == row.total() ? 0 : row.hidden() == 0 ? 2 : 1);
			Text name = this.ctx.tr("kind." + row.kind().key());
			int nameX = x + BOX + Theme.GAP;
			DrawUtil.text(canvas, name, nameX, textY, Theme.GOLD);
			Text status = row.hidden() == row.total() ? this.ctx.tr("group.all_hidden") : this.ctx.tr("group.hidden", row.hidden(), row.total());
			if (row.hidden() > 0) {
				DrawUtil.text(canvas, status, nameX + canvas.textWidth(name) + Theme.GAP, textY, Theme.FAINT);
			}
			return;
		}
		PacketEntry entry = row.entry();
		int boxX = x + TYPE_INDENT;
		this.box(canvas, boxX, y, entry.hidden() ? 0 : 2);
		int nameX = boxX + BOX + Theme.GAP;
		int barX = this.barX(x, width);
		int nameWidth = DrawUtil.textClipped(canvas, PacketViewUtil.display(entry.name()), nameX, textY, barX - Theme.GAP - nameX, entry.hidden() ? Theme.FAINT : Theme.TEXT);
		if (entry.hidden()) {
			int tagX = nameX + nameWidth + Theme.GAP;
			DrawUtil.textClipped(canvas, this.ctx.tr("tag.hidden"), tagX, textY, barX - Theme.GAP - tagX, Theme.DIM);
		}
		this.bar(canvas, barX, y + LINE / 2 - 1, entry);
		this.count(canvas, entry.stats().incoming(), x + width - COUNT_WIDTH, textY, entry.hidden() ? Theme.FAINT : Theme.AQUA);
		this.count(canvas, entry.stats().outgoing(), x + width, textY, entry.hidden() ? Theme.FAINT : Theme.GOLD);
	}

	private int barX(int x, int width) {
		return x + width - COUNT_WIDTH * 2 - Theme.GAP * 2 - BAR_WIDTH;
	}

	private void bar(Canvas canvas, int x, int y, PacketEntry entry) {
		DrawUtil.rect(canvas, x, y, BAR_WIDTH, 2, BAR_TRACK);
		int max = 1;
		for (PacketEntry other : this.entries) {
			max = Math.max(max, other.stats().total());
		}
		int total = entry.stats().total();
		int fill = Math.max(total > 0 ? 1 : 0, (int) Math.round(BAR_WIDTH * Math.sqrt(total) / Math.sqrt(max)));
		DrawUtil.rect(canvas, x, y, fill, 2, entry.hidden() ? Theme.DIM : total > FLOOD ? Theme.RED : Theme.GREEN);
	}

	private void count(Canvas canvas, int value, int right, int y, int color) {
		DrawUtil.textRight(canvas, Text.literal(value == 0 ? NONE : String.valueOf(value)), right, y, value == 0 ? Theme.DIM : color);
	}

	private void box(Canvas canvas, int x, int y, int state) {
		int boxY = y + (LINE - BOX) / 2;
		DrawUtil.rect(canvas, x, boxY, BOX, BOX, Theme.FIELD);
		DrawUtil.outline(canvas, x, boxY, BOX, BOX, Theme.FIELD_BORDER);
		if (state == 2) {
			DrawUtil.rect(canvas, x + 2, boxY + 2, BOX - 4, BOX - 4, Theme.GREEN);
		} else if (state == 1) {
			DrawUtil.rect(canvas, x + 2, boxY + BOX / 2 - 1, BOX - 4, 2, Theme.LABEL);
		}
	}

	@Override
	protected void renderPanelBackground(Canvas canvas, int mouseX, int mouseY, float delta) {
		super.renderPanelBackground(canvas, mouseX, mouseY, delta);
		this.renderRecording(canvas);
		if (this.tab == TAB_RATE) {
			return;
		}
		int x = this.list.contentX() + 2;
		int width = this.list.contentWidth() - 4;
		int y = this.contentY + 2;
		DrawUtil.well(canvas, this.list.x(), this.contentY, this.list.width(), LINE);
		if (this.tab == TAB_LOG) {
			DrawUtil.text(canvas, this.ctx.tr("column.time"), x + 2, y, Theme.LABEL);
			int nameX = x + 2 + TIME_WIDTH;
			DrawUtil.text(canvas, this.ctx.tr("column.packet"), nameX, y, Theme.LABEL);
			DrawUtil.text(canvas, this.ctx.tr("column.summary"), nameX + this.nameWidth(width), y, Theme.LABEL);
			this.renderDetail(canvas);
		} else {
			DrawUtil.text(canvas, this.ctx.tr("column.type"), x + TYPE_INDENT + BOX + Theme.GAP, y, Theme.LABEL);
			DrawUtil.text(canvas, this.ctx.tr("column.often"), this.barX(x, width), y, Theme.LABEL);
			DrawUtil.textRight(canvas, this.ctx.tr("column.in"), x + width - COUNT_WIDTH, y, Theme.LABEL);
			DrawUtil.textRight(canvas, this.ctx.tr("column.out"), x + width, y, Theme.LABEL);
			int hidden = 0;
			for (PacketEntry entry : this.entries) {
				if (entry.hidden()) {
					hidden++;
				}
			}
			Text status = this.ctx.tr("types.status", this.entries.size() - hidden, hidden);
			int right = this.bodyX + this.bodyWidth;
			int statusWidth = DrawUtil.textClipped(canvas, status, this.statusX, this.bodyY + 4, right - this.statusX, Theme.FAINT);
			Text hint = this.ctx.tr("types.status.hint");
			int hintX = this.statusX + statusWidth + Theme.GAP * 2;
			if (hintX + canvas.textWidth(hint) <= right) {
				DrawUtil.text(canvas, hint, hintX, this.bodyY + 4, Theme.DIM);
			}
		}
		if (this.list.count() == 0) {
			String key = this.tab == TAB_TYPES ? "empty.types" : this.log.size() == 0 ? "empty.log" : "empty.filtered";
			DrawUtil.textCentered(canvas, this.ctx.tr(key), this.list.x() + this.list.width() / 2, this.list.y() + this.list.height() / 2 - 4, Theme.FAINT);
		}
	}

	private void renderRecording(Canvas canvas) {
		Text label = this.recordingLabel();
		int color = this.source != null ? Theme.LIGHT_PURPLE : this.log.paused() ? Theme.GOLD : Theme.GREEN;
		int right = this.width - Theme.PAD;
		int textX = right - canvas.textWidth(label);
		DrawUtil.text(canvas, label, textX, this.headerY + 4, color);
		DrawUtil.rect(canvas, textX - Theme.GAP - 5, this.headerY + 5, 5, 5, color);
	}

	private void renderDetail(Canvas canvas) {
		int x = this.bodyX + this.listWidth + Theme.GAP;
		int width = this.bodyWidth - this.listWidth - Theme.GAP;
		int bottom = this.bodyY + this.bodyHeight;
		DrawUtil.well(canvas, x, this.contentY, width, bottom - this.contentY);
		PacketMessage message = this.selected;
		if (message == null) {
			DrawUtil.textCentered(canvas, this.ctx.tr("detail.hint"), x + width / 2, this.contentY + (bottom - this.contentY) / 2 - 4, Theme.FAINT);
			return;
		}
		int nameWidth = width - 8;
		if (message.bundled()) {
			Text bundle = message.bundleHeader() ? this.ctx.tr("detail.bundle", message.bundle().size()) : this.ctx.tr("detail.part", message.bundle().index() + 1, message.bundle().size());
			DrawUtil.textRight(canvas, bundle, x + width - 4, this.contentY + 4, Theme.LIGHT_PURPLE);
			nameWidth -= canvas.textWidth(bundle) + Theme.GAP;
		}
		Text name = Text.literal(PacketViewUtil.display(message.name()));
		DrawUtil.textClipped(canvas, name.withStyle(name.style().withBold(true)), x + 4, this.contentY + 4, nameWidth, Theme.TEXT);
		Text direction = this.ctx.tr(message.incoming() ? "detail.incoming" : "detail.outgoing", FULL_TIME.format(Instant.ofEpochMilli(message.time())));
		DrawUtil.textClipped(canvas, direction, x + 4, this.contentY + 15, width - 8, message.incoming() ? Theme.AQUA : Theme.GOLD);
		DrawUtil.rect(canvas, x + 1, this.contentY + DETAIL_HEADER - 3, width - 2, 1, Theme.SEPARATOR_LIGHT);
		if (this.fields.isEmpty()) {
			DrawUtil.text(canvas, this.ctx.tr("detail.empty"), x + 4, this.contentY + DETAIL_HEADER + 2, Theme.FAINT);
		}
	}

	private void copy() {
		StringBuilder out = new StringBuilder();
		if (this.selected != null) {
			out.append(this.line(this.selected)).append("\n\n").append(PacketFieldUtil.text(this.selected.fields()));
		} else {
			for (PacketRow row : this.rows) {
				out.append(this.line(row.message()));
				if (row.count() > 1) {
					out.append(" x").append(row.count());
				}
				out.append(' ').append(PacketViewUtil.summary(row.message())).append('\n');
			}
		}
		this.ctx.client().system().setClipboard(out.toString().strip());
		this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr("copied"));
	}

	private String line(PacketMessage message) {
		return FULL_TIME.format(Instant.ofEpochMilli(message.time())) + " " + (message.incoming() ? "IN " : "OUT") + " " + (message.bundled() && !message.bundleHeader() ? PART_INDENT : "") + message.name();
	}
}
