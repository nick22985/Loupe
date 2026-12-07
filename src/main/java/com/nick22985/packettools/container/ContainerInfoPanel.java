package com.nick22985.packettools.container;

import com.nick22985.lib.config.Setting;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.container.ContainerInfo;
import java.util.List;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class ContainerInfoPanel {
	private static final int PREVIEW = 60;

	private final ModuleContext ctx;
	private final Setting<Boolean> shown;

	public ContainerInfoPanel(ModuleContext ctx, Setting<Boolean> shown) {
		this.ctx = ctx;
		this.shown = shown;
	}

	public List<Text> lines(ContainerInfo info) {
		if (!this.shown.get()) {
			return List.of();
		}
		return List.of(info.title(), this.ctx.tr("ids", info.syncId(), info.revision()).withStyle(Style.EMPTY.withColor(Formatting.GRAY)), Text.literal(this.preview(info.titleJson())).withStyle(Style.EMPTY.withColor(Formatting.DARK_GRAY)), this.ctx.tr("copy_hint").withStyle(Style.EMPTY.withColor(Formatting.AQUA)));
	}

	private String preview(String json) {
		return json.length() <= PREVIEW ? json : json.substring(0, PREVIEW - 3) + "...";
	}

	public void copy(ContainerInfo info) {
		this.ctx.client().system().setClipboard(info.titleJson());
		this.ctx.client().screens().toast(this.ctx.tr("module.name"), this.ctx.tr("copied"));
	}
}
