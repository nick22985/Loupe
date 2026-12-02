package com.nick22985.forensics.render;

import com.nick22985.forensics.api.Annotation;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.render.util.RenderUtil;
import com.nick22985.lib.platform.Position;
import com.nick22985.lib.render.MeshBuilder;
import com.nick22985.lib.render.WorldLayer;
import com.nick22985.lib.text.LegacyTextSyntax;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class AnnotationsLayer implements WorldLayer {
	private static final double LIFT = 1.0;
	private static final double CROSS = 0.5;
	private static final float SCALE = 1;
	private final RenderState state;

	public AnnotationsLayer(RenderState state) {
		this.state = state;
	}

	@Override
	public boolean visible() {
		return this.state.settings().annotations();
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
		if (session == null) {
			return;
		}
		int foreground = this.state.settings().foreground();
		int background = this.state.settings().background();
		for (Annotation annotation : session.annotations().list()) {
			Position centre = RenderUtil.centre(annotation.pos());
			mesh.cross(centre, CROSS, foreground, 2);
			mesh.billboard(new Position(centre.x(), centre.y() + LIFT, centre.z()), LegacyTextSyntax.INSTANCE.parse(annotation.text()), foreground, background, SCALE);
		}
	}
}
