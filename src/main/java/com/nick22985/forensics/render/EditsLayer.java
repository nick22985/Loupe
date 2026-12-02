package com.nick22985.forensics.render;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.Edit;
import com.nick22985.lib.render.MeshBuilder;
import com.nick22985.lib.render.WorldLayer;
import com.nick22985.lib.util.ColorUtil;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class EditsLayer implements WorldLayer {
	private static final double OUTSET = 0.002;
	private static final float SHADE = 0.6F;
	private final RenderState state;

	public EditsLayer(RenderState state) {
		this.state = state;
	}

	@Override
	public boolean visible() {
		return this.state.settings().outlines();
	}

	@Override
	public long revision() {
		return this.state.revision();
	}

	@Override
	public double maxDistance() {
		return this.state.settings().maxDistance();
	}

	@Override
	public void build(MeshBuilder mesh) {
		StyleSheet styles = this.state.styles();
		boolean shade = this.state.settings().shadeCreated();
		for (Edit edit : this.state.edits()) {
			StyleRule style = styles.style(edit.block());
			int colour = shade && edit.action() == Action.CREATED ? ColorUtil.shade(style.colour(), SHADE) : style.colour();
			double lo = style.inset() > 0 ? style.inset() : -OUTSET;
			double hi = 1 - lo;
			mesh.box(edit.pos().x() + lo, edit.pos().y() + lo, edit.pos().z() + lo, edit.pos().x() + hi, edit.pos().y() + hi, edit.pos().z() + hi, colour, style.width());
		}
	}
}
