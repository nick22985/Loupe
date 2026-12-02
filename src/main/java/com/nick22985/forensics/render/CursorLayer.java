package com.nick22985.forensics.render;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.render.util.RenderUtil;
import com.nick22985.lib.platform.Position;
import com.nick22985.lib.render.MeshBuilder;
import com.nick22985.lib.render.WorldLayer;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class CursorLayer implements WorldLayer {
	private static final int COLOUR = 0xFFFFFFFF;
	private static final int TRAIL = 0xFFFFFF80;
	private static final double OUTSET = 0.04;
	private static final double CROSS = 1.4;
	private static final double DASH = 0.4;
	private final RenderState state;

	public CursorLayer(RenderState state) {
		this.state = state;
	}

	@Override
	public boolean visible() {
		return this.state.settings().selection();
	}

	@Override
	public long revision() {
		return this.state.revision();
	}

	@Override
	public boolean depthTest() {
		return false;
	}

	@Override
	public void build(MeshBuilder mesh) {
		Selection selection = this.state.selection();
		Edit edit = selection.edit();
		if (edit == null || selection.session() != this.state.session()) {
			return;
		}
		Position centre = RenderUtil.centre(edit.pos());
		mesh.box(edit.pos().x() - OUTSET, edit.pos().y() - OUTSET, edit.pos().z() - OUTSET, edit.pos().x() + 1 + OUTSET, edit.pos().y() + 1 + OUTSET, edit.pos().z() + 1 + OUTSET, COLOUR, 3);
		mesh.cross(centre, CROSS, COLOUR, 2);
		Edit previous = selection.previous();
		if (previous != null) {
			mesh.dashed(RenderUtil.centre(previous.pos()), centre, TRAIL, 2, DASH);
		}
	}
}
