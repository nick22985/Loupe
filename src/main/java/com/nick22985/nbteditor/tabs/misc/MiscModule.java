package com.nick22985.nbteditor.tabs.misc;

import com.nick22985.lib.config.Setting;
import com.nick22985.lib.data.PresetItem;
import com.nick22985.nbteditor.api.editor.EditorTab;
import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.util.PresetUtil;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class MiscModule implements Module {
	@Override
	public String id() {
		return "misc";
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		Setting<String> stored = ctx.config().string("signature", "").hidden();
		Signature signature = new Signature(stored);
		ctx.register(PresetItem.REGISTRY, "color_codes", new PresetItem(ctx.tr("preset.color_codes"), version -> PresetUtil.colorCodes(ctx.tr("preset.color_codes"), version)));
		ctx.register(EditorTab.REGISTRY, MiscTab.ID, new MiscTab(ctx, signature), 90);
		new MiscCommands(ctx, signature).register();
	}
}
