package com.nick22985.forensics.render;

import com.nick22985.forensics.api.Deposit;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.render.util.RenderUtil;
import com.nick22985.lib.platform.Position;
import com.nick22985.lib.render.MeshBuilder;
import com.nick22985.lib.render.WorldLayer;
import com.nick22985.lib.text.Text;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class LabelsLayer implements WorldLayer {
	private static final float SCALE = 1.5F;
	private final RenderState state;

	public LabelsLayer(RenderState state) {
		this.state = state;
	}

	@Override
	public boolean visible() {
		return this.state.settings().labels();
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
	public double maxDistance() {
		return this.state.settings().maxDistance();
	}

	@Override
	public void build(MeshBuilder mesh) {
		Session session = this.state.session();
		Position camera = this.state.camera();
		if (session == null || camera == null) {
			return;
		}
		double range = (double) this.state.settings().maxDistance() * this.state.settings().maxDistance();
		int background = this.state.settings().background();
		for (Deposit deposit : this.state.ores().deposits(session)) {
			if (deposit.label() == null || RenderUtil.distanceSquared(deposit.label(), camera) > range || !session.filter().test(deposit.firstEdit())) {
				continue;
			}
			int colour = this.state.styles().style(deposit.firstEdit().block()).colour() | 0xFF000000;
			mesh.billboard(deposit.label(), Text.literal(Integer.toString(deposit.number())), colour, background, SCALE);
		}
	}
}
