package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.forensics.api.TabHost;
import com.nick22985.lib.config.ConfigSection;
import com.nick22985.lib.config.Setting;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.Widget;
import com.nick22985.lib.ui.widget.Checkbox;
import com.nick22985.lib.ui.widget.Row;
import com.nick22985.lib.ui.widget.RowList;
import com.nick22985.lib.ui.widget.TextField;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.SettingControlUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class SettingsTab implements ForensicsTab {
	private static final int ROW = 18;
	private static final int HEADER = 13;
	private static final int CONTROL_WIDTH = 110;
	private static final int WIDE_CONTROL_WIDTH = 170;
	private static final int SEARCH_WIDTH = 140;
	private final ModuleContext ctx;
	private final ScreenLauncher launcher;
	private TabHost screen;
	private RowList list;
	private String query = "";
	private int width;

	public SettingsTab(ModuleContext ctx, ScreenLauncher launcher) {
		this.ctx = ctx;
		this.launcher = launcher;
	}

	@Override
	public String id() {
		return "settings";
	}

	@Override
	public Text title() {
		return this.ctx.tr("tab.settings");
	}

	@Override
	public String group() {
		return SETUP;
	}

	@Override
	public boolean needsSession() {
		return false;
	}

	@Override
	public long revision() {
		return 0;
	}

	@Override
	public void build(TabHost screen, Rect area) {
		this.screen = screen;
		this.width = area.width();
		TextField search = screen.add(new TextField(this.query).placeholder(this.ctx.tr("settings.search")).onChange(value -> {
			this.query = value;
			this.refresh();
		}));
		search.bounds(area.x(), area.y(), Math.min(SEARCH_WIDTH, area.width()), Theme.FIELD_HEIGHT);
		int top = area.y() + Theme.FIELD_HEIGHT + Theme.GAP;
		this.list = screen.add(new RowList());
		this.list.bounds(area.x(), top, area.width(), area.bottom() - top);
		screen.footer(this.ctx.tr("settings.reset"), () -> {
			for (ConfigSection section : this.sections()) {
				for (Setting<?> setting : section.settings()) {
					setting.reset();
				}
			}
			this.screen.rebuild();
		});
		screen.footer(this.ctx.tr("settings.hud"), () -> this.ctx.client().screens().open(new HudEditScreen(this.ctx, () -> this.launcher.open(this.id()))));
		screen.footerNote(() -> this.ctx.tr("settings.note"));
		this.refresh();
	}

	@Override
	public void refresh() {
		String needle = this.query.trim().toLowerCase(Locale.ROOT);
		List<Row> rows = new ArrayList<>();
		for (ConfigSection section : this.sections()) {
			Text name = Text.translatable(section.namespace() + "." + section.id() + ".module.name");
			boolean headed = false;
			String category = null;
			for (Setting<?> setting : section.settings()) {
				if (setting.isHidden() || !needle.isEmpty() && !this.matches(section, setting, needle)) {
					continue;
				}
				Widget control = SettingControlUtil.control(setting);
				if (control == null) {
					continue;
				}
				if (!headed) {
					rows.add(this.header(name, Theme.GOLD));
					headed = true;
				}
				if (!setting.category().equals(category)) {
					category = setting.category();
					rows.add(this.header(Text.translatable(section.namespace() + "." + section.id() + ".config.category." + category), Theme.LABEL));
				}
				rows.add(this.row(setting, control));
			}
		}
		if (rows.isEmpty()) {
			Row row = new Row(ROW);
			row.decorate((canvas, self) -> DrawUtil.text(canvas, this.ctx.tr("settings.none"), self.x() + 4, self.y() + 5, Theme.FAINT));
			rows.add(row);
		}
		this.list.rows(rows);
	}

	private List<ConfigSection> sections() {
		List<ConfigSection> sections = new ArrayList<>();
		for (ConfigSection section : this.ctx.kernel().config().sections()) {
			if (section.namespace().equals(this.ctx.namespace()) && section.settings().stream().anyMatch(setting -> !setting.isHidden())) {
				sections.add(section);
			}
		}
		return sections;
	}

	private boolean matches(ConfigSection section, Setting<?> setting, String needle) {
		String text = setting.key() + " " + this.screen.host().translate(setting.translationKey()) + " " + this.screen.host().translate(setting.translationKey() + ".desc") + " " + this.screen.host().translate(section.namespace() + "." + section.id() + ".module.name");
		return text.toLowerCase(Locale.ROOT).contains(needle);
	}

	private Row row(Setting<?> setting, Widget control) {
		Text label = setting.needsRestart() ? setting.label().append(" *") : setting.label();
		Row row = new Row(ROW);
		row.decorate((canvas, self) -> DrawUtil.textClipped(canvas, label, self.x() + 4, self.y() + 5, self.width() / 2 - 8, Theme.TEXT));
		row.tooltip(Text.translatable(setting.translationKey() + ".desc"));
		if (control instanceof Checkbox checkbox) {
			row.placeRight(checkbox, 4, (ROW - Checkbox.BOX) / 2, Checkbox.BOX, Checkbox.BOX);
		} else {
			int width = SettingControlUtil.wide(setting) ? WIDE_CONTROL_WIDTH : CONTROL_WIDTH;
			row.placeRight(control, 2, 1, Math.min(width, this.width / 2), ROW - 2);
		}
		return row;
	}

	private Row header(Text label, int color) {
		Row row = new Row(HEADER);
		row.decorate((canvas, self) -> DrawUtil.textClipped(canvas, label, self.x() + 2, self.y() + 3, self.width() - 4, color));
		return row;
	}
}
