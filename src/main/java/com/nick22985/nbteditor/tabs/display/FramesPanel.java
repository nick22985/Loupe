package com.nick22985.nbteditor.tabs.display;

import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.widget.ModalPanel;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class FramesPanel extends ModalPanel {
	private static final int WIDTH = 320;
	private static final int CONTENT_HEIGHT = 236;

	private final List<TextureFrames> textures;
	private final FrameViewer viewer;

	public FramesPanel(ModuleContext ctx, Text title, List<TextureFrames> textures) {
		super(title, WIDTH);
		this.textures = textures;
		this.viewer = this.content(new FrameViewer(ctx, textures), CONTENT_HEIGHT);
		this.hint(ctx.tr("models.frames.keys"));
		this.defaultAction(this.closingAction(Text.translatable("gui.done"), null));
	}

	public FrameViewer viewer() {
		return this.viewer;
	}

	@Override
	protected void onClosed() {
		for (TextureFrames texture : this.textures) {
			texture.close();
		}
	}
}
