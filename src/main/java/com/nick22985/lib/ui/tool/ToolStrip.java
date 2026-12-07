package com.nick22985.lib.ui.tool;

import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.MouseInput;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.UiHost;
import com.nick22985.lib.ui.UiScreen;
import com.nick22985.lib.ui.widget.MenuOption;
import com.nick22985.lib.ui.widget.PopoverMenu;
import com.nick22985.lib.ui.widget.TabBar;
import com.nick22985.lib.ui.widget.TabSpec;
import com.nick22985.lib.util.DrawUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class ToolStrip extends TabBar {
	public static final int HEIGHT = TabBar.HEIGHT + 2;

	private final UiScreen owner;
	private final Consumer<TabSpec> open;

	private ToolStrip(UiScreen owner, List<TabSpec> tabs, String selected, Consumer<TabSpec> open) {
		super(tabs, selected, open);
		this.owner = owner;
		this.open = open;
	}

	public static ToolStrip of(UiScreen screen) {
		UiHost host = screen.host();
		List<ToolTab> tools = host == null ? List.of() : host.tools();
		List<TabSpec> tabs = new ArrayList<>();
		String selected = null;
		for (int i = 0; i < tools.size(); i++) {
			String id = String.valueOf(i);
			ToolTab tool = tools.get(i);
			TabSpec tab = TabSpec.of(id, tool.label());
			if (selected == null && tool.current().test(screen)) {
				selected = id;
			} else {
				Text reason = tool.unavailable().get();
				if (reason != null) {
					tab = tab.unavailable(reason);
				}
			}
			tabs.add(tab);
		}
		if (selected == null || tabs.size() < 2) {
			return null;
		}
		return new ToolStrip(screen, tabs, selected, tab -> screen.leave(() -> {
			host.switching(screen);
			tools.get(Integer.parseInt(tab.id())).open().run();
		}));
	}

	public void place(int screenWidth) {
		this.bounds(Theme.PAD, 1, screenWidth - Theme.PAD * 2, TabBar.HEIGHT);
		UiHost host = this.owner.host();
		if (host != null && this.overflows(host)) {
			this.more(Text.translatable("nick22985lib.tools.more"), this::openOverflow);
		}
	}

	private void openOverflow(List<TabSpec> overflow) {
		String current = this.selected();
		List<MenuOption> options = new ArrayList<>();
		for (TabSpec tab : overflow) {
			options.add(MenuOption.of(tab.label(), () -> {
				if (!tab.id().equals(current)) {
					this.open.accept(tab);
				}
			}).enabled(tab.available()).checked(tab.id().equals(current)).tooltip(tab.unavailableReason()));
		}
		this.owner.openOverlay(new PopoverMenu(this.right(), this.bottom(), false, options));
	}

	@Override
	public void render(Canvas canvas, int mouseX, int mouseY, float delta) {
		int screenWidth = this.screen().width();
		DrawUtil.rect(canvas, 0, 0, screenWidth, HEIGHT - 1, Theme.WELL);
		DrawUtil.rect(canvas, 0, HEIGHT - 1, screenWidth, 1, Theme.SEPARATOR_LIGHT);
		super.render(canvas, mouseX, mouseY, delta);
	}

	@Override
	public boolean mouseClicked(MouseInput input) {
		String current = this.selected();
		boolean handled = super.mouseClicked(input);
		this.selected(current);
		return handled;
	}
}
