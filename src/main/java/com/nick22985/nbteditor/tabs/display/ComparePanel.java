package com.nick22985.nbteditor.tabs.display;

import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.widget.ModalPanel;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class ComparePanel extends ModalPanel {
	private static final int WIDTH = 420;
	private static final int CONTENT_HEIGHT = 260;

	private final TextureCompare compare;

	public ComparePanel(ModuleContext ctx, Text title, ModelTextures textures, List<ModelTexture> picks) {
		super(title, WIDTH);
		TextureCompare compare = new TextureCompare(ctx, textures, picks);
		this.compare = this.content(compare, compare.fit(WIDTH - PAD_X * 2, CONTENT_HEIGHT));
		compare.onShow(() -> this.contentHeight(compare.fit(WIDTH - PAD_X * 2, CONTENT_HEIGHT)));
		this.defaultAction(this.closingAction(Text.translatable("gui.done"), null));
	}

	public TextureCompare compare() {
		return this.compare;
	}

	@Override
	protected void onClosed() {
		this.compare.close();
	}
}
