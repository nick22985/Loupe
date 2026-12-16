package com.nick22985.forensics.render;

import com.nick22985.forensics.api.ItemFlow;
import com.nick22985.forensics.api.PlayerColours;
import com.nick22985.forensics.api.util.FlowUtil;
import com.nick22985.forensics.render.util.RenderUtil;
import com.nick22985.lib.platform.Position;
import com.nick22985.lib.render.MeshBuilder;
import com.nick22985.lib.render.WorldLayer;
import java.util.List;

/**
 * @author nick22985 Created on 12/13/26 for NBT-Editor
 */
public final class FlowsLayer implements WorldLayer {
	private static final float WIDTH = 2.5F;
	private static final double ARROW = 0.6;
	private static final double LIFT = 0.25;
	private final RenderState state;

	public FlowsLayer(RenderState state) {
		this.state = state;
	}

	@Override
	public boolean visible() {
		return this.state.settings().flows();
	}

	@Override
	public long revision() {
		return this.state.revision();
	}

	@Override
	public boolean depthTest() {
		return !this.state.settings().vectorsThroughWalls();
	}

	@Override
	public double maxDistance() {
		return this.state.settings().maxDistance();
	}

	@Override
	public void build(MeshBuilder mesh) {
		PlayerColours colours = this.state.colours();
		for (ItemFlow flow : FlowUtil.flows(this.state.edits(), FlowUtil.WINDOW)) {
			Position from = RenderUtil.centre(flow.from());
			Position to = RenderUtil.centre(flow.to());
			Segment segment = new Segment(new Position(from.x(), from.y() + LIFT, from.z()), new Position(to.x(), to.y() + LIFT, to.z()));
			int colour = colours.colour(flow.player());
			mesh.line(segment.from(), segment.to(), colour, WIDTH);
			List<Position> arrow = RenderUtil.arrow(segment, Math.min(ARROW, segment.length() / 2));
			if (arrow.size() == 3) {
				mesh.line(arrow.get(0), arrow.get(1), colour, WIDTH);
				mesh.line(arrow.get(0), arrow.get(2), colour, WIDTH);
			}
		}
	}
}
