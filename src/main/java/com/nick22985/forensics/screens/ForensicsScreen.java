package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.Undo;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.api.Display;
import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.TabHost;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.PanelScreen;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.ButtonStyle;
import com.nick22985.lib.ui.widget.Label;
import com.nick22985.lib.ui.widget.TabBar;
import com.nick22985.lib.ui.widget.TabSpec;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ForensicsScreen extends PanelScreen implements TabHost {
	private static final int TOGGLE_PAD = 8;
	private static final int TOGGLE_GAP = 2;
	private final ModuleContext ctx;
	private final ScreenLauncher launcher;
	private final List<ForensicsTab> tabs;
	private final List<ScreenToggle> toggles = new ArrayList<>();
	private ForensicsTab tab;
	private Session session;
	private long revision;
	private int togglesLeft;
	private Button undo;

	public ForensicsScreen(ModuleContext ctx, ScreenLauncher launcher, String tab) {
		super(ctx.tr("screen.title"));
		this.ctx = ctx;
		this.launcher = launcher;
		this.tabs = ctx.registry(ForensicsTab.REGISTRY).values();
		this.tab = this.tab(tab);
	}

	public ModuleContext ctx() {
		return this.ctx;
	}

	@Override
	public Session session() {
		return this.session;
	}

	@Override
	public String selected() {
		return this.tab.id();
	}

	@Override
	public void select(String id) {
		this.tab = this.tab(id);
		this.launcher.remember(this.tab.id());
		this.rebuild();
	}

	@Override
	public Button footer(Text label, Runnable onPress) {
		return this.footerButton(label, onPress);
	}

	@Override
	public Label footerNote(Supplier<Text> text) {
		Label label = this.add(new Label(text).color(Theme.FAINT));
		label.bounds(this.bodyX, this.footerY + (Theme.BUTTON_HEIGHT - 8) / 2, this.footerLeftWidth(), Theme.ROW);
		return label;
	}

	private ForensicsTab tab(String id) {
		for (ForensicsTab candidate : this.tabs) {
			if (candidate.id().equals(id)) {
				return candidate;
			}
		}
		return this.tabs.get(0);
	}

	private Session active() {
		return this.ctx.services().get(Sessions.class).active();
	}

	@Override
	protected Text subtitle() {
		String server = this.ctx.services().get(Sessions.class).server();
		Session session = this.active();
		if (server == null || session == null) {
			return null;
		}
		return this.ctx.tr("screen.subtitle", server, session.store().size());
	}

	@Override
	protected int headerRight() {
		return this.togglesLeft - Theme.GAP;
	}

	@Override
	protected void buildPanel() {
		this.buildToggles();
		List<TabSpec> specs = new ArrayList<>();
		for (ForensicsTab candidate : this.tabs) {
			specs.add(TabSpec.of(candidate.id(), candidate.title()));
		}
		this.add(new TabBar(specs, this.tab.id(), spec -> this.select(spec.id()))).bounds(this.bodyX, this.bodyY, this.bodyWidth, TabBar.HEIGHT);
		int top = this.bodyY + TabBar.HEIGHT + Theme.GAP;
		Rect area = new Rect(this.bodyX, top, this.bodyWidth, this.bodyY + this.bodyHeight - top);
		this.doneButton();
		this.session = this.active();
		if (this.tab.needsSession() && this.session == null) {
			this.add(new Label(this.ctx.tr("screen.no_session")).color(Theme.FAINT)).bounds(area.x() + Theme.GAP, area.y() + Theme.GAP, area.width() - Theme.GAP * 2, Theme.ROW);
		} else {
			this.tab.build(this, area);
		}
		this.revision = this.tab.revision();
	}

	private void buildToggles() {
		this.toggles.clear();
		this.undo = null;
		this.togglesLeft = this.width - Theme.PAD;
		Display display = this.ctx.services().find(Display.class).orElse(null);
		if (display == null) {
			this.undoButton();
			return;
		}
		List<String> layers = new ArrayList<>(display.layers());
		Collections.reverse(layers);
		for (String layer : layers) {
			this.toggle("layer." + layer, () -> display.layer(layer), on -> display.layer(layer, on));
		}
		this.toggle("layer.shown", display::shown, display::shown);
		this.undoButton();
	}

	private void undoButton() {
		Undo undo = this.ctx.services().get(Undo.class);
		Text label = this.ctx.tr("undo");
		int width = this.host().textWidth(label) + TOGGLE_PAD;
		this.togglesLeft -= width + TOGGLE_GAP * 3;
		Button button = new Button(label, () -> {
			Text undone = undo.undo();
			if (undone != null) {
				this.host().toast(this.ctx.tr("undone"), undone);
			}
		}).style(ButtonStyle.FLAT);
		button.tooltip(() -> {
			Text next = undo.peek();
			return List.of(next == null ? this.ctx.tr("undo.none") : this.ctx.tr("undo.next", next));
		});
		this.add(button).bounds(this.togglesLeft, Theme.PAD, width, Theme.BUTTON_HEIGHT);
		this.togglesLeft -= TOGGLE_GAP;
		this.undo = button;
		button.enabled(undo.size() > 0);
	}

	private void toggle(String key, BooleanSupplier state, Consumer<Boolean> set) {
		Text label = this.ctx.tr(key);
		int width = this.host().textWidth(label) + TOGGLE_PAD;
		this.togglesLeft -= width;
		Button button = new Button(label, () -> set.accept(!state.getAsBoolean())).style(ButtonStyle.FLAT).selected(state.getAsBoolean());
		button.tooltip(this.ctx.tr(key + ".desc"));
		this.add(button).bounds(this.togglesLeft, Theme.PAD, width, Theme.BUTTON_HEIGHT);
		this.togglesLeft -= TOGGLE_GAP;
		this.toggles.add(new ScreenToggle(button, state));
	}

	@Override
	protected void onTick() {
		for (ScreenToggle toggle : this.toggles) {
			toggle.button().selected(toggle.state().getAsBoolean());
		}
		if (this.undo != null) {
			this.undo.enabled(this.ctx.services().get(Undo.class).size() > 0);
		}
		if (this.active() != this.session) {
			this.rebuild();
			return;
		}
		long revision = this.tab.revision();
		if (revision != this.revision) {
			this.revision = revision;
			this.tab.refresh();
		}
	}

	@Override
	public boolean filesDropped(List<Path> paths) {
		return this.tab.dropped(paths);
	}
}
