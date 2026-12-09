package com.nick22985.builder.runner;

import com.nick22985.builder.runner.util.ScriptUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextColor;
import com.nick22985.lib.ui.PanelScreen;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.Label;
import com.nick22985.lib.ui.widget.NavItem;
import com.nick22985.lib.ui.widget.NavList;
import com.nick22985.lib.ui.widget.NumberField;
import com.nick22985.lib.ui.widget.TextArea;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.ModalUtil;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class RunnerScreen extends PanelScreen {
	private static final int DELAY_WIDTH = 44;
	private static final int SAVE_TICKS = 10;
	private static final String NEW_NAME = "Script";

	private final ModuleContext ctx;
	private final RunnerSettings settings;
	private final CommandRunner runner;
	private final ScriptStore store;
	private List<String> names = List.of();
	private String current;
	private String text = "";
	private boolean dirty;
	private boolean relist;
	private int idle;
	private List<ScriptLine> commands = List.of();
	private TextArea area;
	private Button run;
	private Button rename;
	private Button delete;
	private long seen = -1;

	public RunnerScreen(ModuleContext ctx, RunnerSettings settings, CommandRunner runner, ScriptStore store) {
		super(ctx.tr("title"));
		this.ctx = ctx;
		this.settings = settings;
		this.runner = runner;
		this.store = store;
		this.names = store.list();
		String selected = settings.selected().get();
		String running = runner.script();
		this.open(running != null && this.names.contains(running) ? running : this.names.contains(selected) ? selected : this.names.isEmpty() ? null : this.names.get(0));
	}

	@Override
	protected Text subtitle() {
		if (this.runner.running()) {
			return this.ctx.tr("subtitle.running", this.runner.script(), this.runner.sent(), this.runner.total());
		}
		if (this.commands.isEmpty()) {
			return null;
		}
		return this.ctx.tr("subtitle", this.commands.size(), ScriptUtil.seconds(this.commands.size(), this.settings.delay().get()));
	}

	@Override
	protected void buildPanel() {
		int navWidth = DrawUtil.clamp(this.bodyWidth / 4, 80, 140);
		List<NavItem> items = new ArrayList<>();
		for (String name : this.names) {
			items.add(NavItem.of(name, Text.literal(name), null).badge(() -> name.equals(this.runner.script()) ? this.runner.sent() + "/" + this.runner.total() : null));
		}
		this.add(new NavList(items, this.current, item -> this.select(item.id()))).bounds(this.bodyX, this.bodyY, navWidth, this.bodyHeight);
		int left = this.bodyX + navWidth + Theme.GAP;
		int right = this.bodyX + this.bodyWidth;
		Text delayLabel = this.ctx.tr("delay");
		int labelWidth = this.host().textWidth(delayLabel);
		this.add(new Label(delayLabel).color(Theme.LABEL)).bounds(left + 1, this.bodyY + 4, labelWidth, Theme.LINE);
		int fieldX = left + labelWidth + Theme.GAP + 1;
		NumberField delay = new NumberField(true, this.settings.delay().get()).range(1, 1200).onValue(value -> this.settings.delay().set((int) value));
		this.add(delay).bounds(fieldX, this.bodyY, DELAY_WIDTH, Theme.FIELD_HEIGHT);
		int hintX = fieldX + DELAY_WIDTH + Theme.GAP;
		this.add(new Label(this.ctx.tr("delay.hint")).color(Theme.FAINT)).bounds(hintX, this.bodyY + 4, right - hintX, Theme.LINE);
		int areaY = this.bodyY + Theme.FIELD_HEIGHT + Theme.GAP;
		this.area = this.add(new TextArea());
		this.area.lineNumbers(true).placeholder(this.ctx.tr(this.current == null ? "placeholder.new" : "placeholder")).value(this.text);
		this.area.onChange(this::edited);
		this.area.bounds(left, areaY, right - left, this.bodyY + this.bodyHeight - areaY);
		this.doneButton();
		this.run = this.footerButton(this.runLabel(), this::toggle);
		this.delete = this.footerButton(this.ctx.tr("delete"), this::delete);
		this.rename = this.footerButton(this.ctx.tr("rename"), this::rename);
		this.footerButton(this.ctx.tr("new"), this::create);
		this.footerButton(this.ctx.tr("folder"), this::folder);
		this.parse();
		this.refresh();
	}

	@Override
	protected void onTick() {
		if (this.relist) {
			this.relist = false;
			int cursor = this.area.buffer().cursor();
			this.rebuild();
			this.setFocus(this.area);
			this.area.buffer().moveTo(cursor, false);
		}
		if (this.dirty && ++this.idle >= SAVE_TICKS) {
			this.save();
		}
		if (this.runner.version() != this.seen) {
			this.refresh();
		}
	}

	@Override
	public void onRemoved() {
		this.save();
	}

	private void open(String name) {
		this.current = name;
		this.text = "";
		this.dirty = false;
		if (name != null) {
			this.settings.selected().set(name);
			try {
				this.text = this.store.load(name);
			} catch (IOException e) {
				this.ctx.log().warn("Couldn't read script " + name + ": " + e.getMessage());
			}
		}
		this.commands = ScriptUtil.commands(this.text);
	}

	private void select(String name) {
		if (name.equals(this.current)) {
			return;
		}
		this.save();
		this.open(name);
		this.rebuild();
	}

	private void edited(String value) {
		this.text = value;
		this.dirty = true;
		this.idle = 0;
		if (this.current == null && !value.isBlank()) {
			this.current = ScriptUtil.unique(NEW_NAME, this.names);
			this.settings.selected().set(this.current);
			this.save();
			this.names = this.store.list();
			this.relist = true;
		}
		this.parse();
	}

	private void save() {
		if (!this.dirty || this.current == null) {
			return;
		}
		try {
			this.store.save(this.current, this.text);
			this.dirty = false;
		} catch (IOException e) {
			this.dirty = false;
			ModalUtil.error(this, this.ctx.tr("title"), this.ctx.tr("error.save", this.current, e.getMessage()));
		}
	}

	private void create() {
		this.save();
		ModalUtil.input(this, this.ctx.tr("new.title"), ScriptUtil.unique(NEW_NAME, this.names), this::validate, value -> {
			String name = ScriptUtil.clean(value);
			try {
				this.store.save(name, "");
			} catch (IOException e) {
				ModalUtil.error(this, this.ctx.tr("title"), this.ctx.tr("error.save", name, e.getMessage()));
				return;
			}
			this.names = this.store.list();
			this.open(name);
			this.rebuild();
		});
	}

	private void rename() {
		if (this.current == null) {
			return;
		}
		this.save();
		String from = this.current;
		ModalUtil.input(this, this.ctx.tr("rename.title", from), from, value -> ScriptUtil.clean(value).equalsIgnoreCase(from) ? null : this.validate(value), value -> {
			String name = ScriptUtil.clean(value);
			if (name.equals(from)) {
				return;
			}
			try {
				this.store.rename(from, name);
			} catch (IOException e) {
				ModalUtil.error(this, this.ctx.tr("title"), this.ctx.tr("error.save", name, e.getMessage()));
				return;
			}
			this.names = this.store.list();
			this.current = name;
			this.settings.selected().set(name);
			this.rebuild();
		});
	}

	private void delete() {
		if (this.current == null) {
			return;
		}
		String name = this.current;
		ModalUtil.confirmDanger(this, this.ctx.tr("delete.title"), this.ctx.tr("delete.message", name), this.ctx.tr("delete"), () -> {
			try {
				this.store.delete(name);
			} catch (IOException e) {
				ModalUtil.error(this, this.ctx.tr("title"), this.ctx.tr("error.save", name, e.getMessage()));
				return;
			}
			this.dirty = false;
			this.names = this.store.list();
			this.open(this.names.isEmpty() ? null : this.names.get(0));
			this.rebuild();
		});
	}

	private void folder() {
		try {
			this.ctx.client().system().openFile(this.store.root());
		} catch (IOException e) {
			ModalUtil.error(this, this.ctx.tr("title"), this.ctx.tr("error.folder", e.getMessage()));
		}
	}

	private Text validate(String value) {
		String name = ScriptUtil.clean(value);
		if (name.isEmpty()) {
			return this.ctx.tr("name.empty");
		}
		for (String taken : this.names) {
			if (taken.equalsIgnoreCase(name)) {
				return this.ctx.tr("name.taken", name);
			}
		}
		return null;
	}

	private void parse() {
		this.commands = ScriptUtil.commands(this.text);
		if (this.run != null) {
			this.run.enabled(this.runner.running() || !this.commands.isEmpty());
		}
	}

	private boolean showingRun() {
		return this.current != null && this.current.equals(this.runner.script());
	}

	private void refresh() {
		this.seen = this.runner.version();
		boolean running = this.runner.running();
		this.area.editable(!this.showingRun());
		this.area.formatter(this::format);
		this.run.label(this.runLabel());
		this.run.enabled(running || !this.commands.isEmpty());
		this.rename.enabled(this.current != null && !this.showingRun());
		this.delete.enabled(this.current != null && !this.showingRun());
	}

	private Text runLabel() {
		return this.ctx.tr(this.runner.running() ? "stop" : "run");
	}

	private void toggle() {
		if (this.runner.running()) {
			this.runner.stop();
		} else {
			this.save();
			this.runner.start(this.current, this.commands, this.settings.delay().get());
		}
		this.refresh();
	}

	private Text format(String value) {
		String[] lines = value.split("\n", -1);
		int current = this.showingRun() ? this.runner.currentLine() : -1;
		boolean running = this.showingRun();
		List<Text> parts = new ArrayList<>();
		for (int i = 0; i < lines.length; i++) {
			if (i > 0) {
				parts.add(Text.literal("\n"));
			}
			parts.add(Text.literal(lines[i], Style.EMPTY.withColor(TextColor.rgb(this.color(lines[i], i, running, current) & 0xFFFFFF))));
		}
		return Text.join(parts);
	}

	private int color(String line, int index, boolean running, int current) {
		if (ScriptUtil.skipped(line)) {
			return Theme.FAINT;
		}
		if (!running) {
			return Theme.FIELD_TEXT;
		}
		if (index == current) {
			return Theme.GOLD;
		}
		return index < current ? Theme.GREEN : Theme.FIELD_TEXT;
	}
}
