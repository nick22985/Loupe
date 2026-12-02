package com.nick22985.forensics.render;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.OreIndex;
import com.nick22985.forensics.api.PlayerColours;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.Timeline;
import com.nick22985.forensics.render.util.RenderUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.CameraView;
import com.nick22985.lib.platform.Position;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class RenderState {
	private static final double MOVE = 32;
	private final ModuleContext ctx;
	private final DisplaySettings settings;
	private long redraws;
	private RenderKey key;
	private Position built;
	private long revision;
	private StyleSheet styles;
	private List<Edit> edits;

	public RenderState(ModuleContext ctx, DisplaySettings settings) {
		this.ctx = ctx;
		this.settings = settings;
	}

	public DisplaySettings settings() {
		return this.settings;
	}

	public void redraw() {
		this.redraws++;
	}

	public long revision() {
		Session session = this.session();
		RenderKey key = new RenderKey(session, session == null ? 0 : session.revision(), this.settings.revision(), this.selection().revision(), this.colours().revision(), this.timelineRevision(), this.redraws);
		Position camera = this.camera();
		boolean moved = camera != null && (this.built == null || RenderUtil.distanceSquared(camera, this.built) > MOVE * MOVE);
		if (!key.equals(this.key) || moved) {
			this.key = key;
			this.built = camera;
			this.styles = null;
			this.edits = null;
			this.revision++;
		}
		return this.revision;
	}

	private long timelineRevision() {
		Timeline timeline = this.timeline();
		return timeline == null ? 0 : timeline.revision();
	}

	public Timeline timeline() {
		return this.ctx.services().find(Timeline.class).orElse(null);
	}

	public Session session() {
		return this.ctx.services().get(Sessions.class).active();
	}

	public Selection selection() {
		return this.ctx.services().get(Selection.class);
	}

	public PlayerColours colours() {
		return this.ctx.services().get(PlayerColours.class);
	}

	public OreIndex ores() {
		return this.ctx.services().get(OreIndex.class);
	}

	public Position camera() {
		CameraView view = this.ctx.client().world().camera();
		return view == null ? null : view.position();
	}

	public StyleSheet styles() {
		if (this.styles == null) {
			this.styles = StyleSheet.of(this.settings.styles(), tag -> this.ctx.client().registries().blockTag(tag), problem -> this.ctx.log().warn("Bad display style " + problem));
		}
		return this.styles;
	}

	public List<Edit> edits() {
		if (this.edits == null) {
			Session session = this.session();
			Position camera = this.camera();
			if (session == null || camera == null) {
				return List.of();
			}
			double distance = this.settings.maxDistance();
			List<Edit> nearby = session.store().around(RenderUtil.chunk(camera.x()), RenderUtil.chunk(camera.z()), RenderUtil.chunkRadius(distance));
			this.edits = RenderUtil.cull(nearby, camera, distance, this.settings.maxEdits(), edit -> this.keep(session, edit));
		}
		return this.edits;
	}

	private boolean keep(Session session, Edit edit) {
		if (edit.action() != Action.CREATED && edit.action() != Action.DESTROYED && edit.action() != Action.REPLACED) {
			return false;
		}
		if (!session.filter().test(edit)) {
			return false;
		}
		Timeline timeline = this.timeline();
		if (timeline != null && timeline.active() && !timeline.applied(edit)) {
			return false;
		}
		return !this.settings.onlyOres() || this.ores().kinds().kind(edit.block()) != null;
	}
}
