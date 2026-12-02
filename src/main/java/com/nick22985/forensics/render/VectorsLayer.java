package com.nick22985.forensics.render;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.PlayerColours;
import com.nick22985.forensics.render.util.RenderUtil;
import com.nick22985.lib.platform.Position;
import com.nick22985.lib.render.MeshBuilder;
import com.nick22985.lib.render.WorldLayer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class VectorsLayer implements WorldLayer {
	private static final float WIDTH = 1.5F;
	private static final double ARROW = 0.5;
	private final RenderState state;

	public VectorsLayer(RenderState state) {
		this.state = state;
	}

	@Override
	public boolean visible() {
		return this.state.settings().vectors();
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
		DisplaySettings settings = this.state.settings();
		boolean creations = settings.vectorCreations().get();
		boolean destructions = settings.vectorDestructions().get();
		Map<String, List<Position>> paths = new LinkedHashMap<>();
		for (Edit edit : this.state.edits()) {
			boolean created = edit.action() == Action.CREATED;
			if (created ? creations : destructions) {
				paths.computeIfAbsent(edit.player(), player -> new ArrayList<>()).add(RenderUtil.centre(edit.pos()));
			}
		}
		PlayerColours colours = this.state.colours();
		double min = settings.vectorMinLength().get();
		for (Map.Entry<String, List<Position>> entry : paths.entrySet()) {
			int colour = colours.colour(entry.getKey());
			for (Segment segment : RenderUtil.path(entry.getValue(), min)) {
				mesh.line(segment.from(), segment.to(), colour, WIDTH);
				List<Position> arrow = RenderUtil.arrow(segment, Math.min(ARROW, segment.length() / 2));
				if (arrow.size() == 3) {
					mesh.line(arrow.get(0), arrow.get(1), colour, WIDTH);
					mesh.line(arrow.get(0), arrow.get(2), colour, WIDTH);
				}
			}
		}
	}
}
