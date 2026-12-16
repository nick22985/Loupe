package com.nick22985.forensics.timeline;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.util.EditTextUtil;
import com.nick22985.forensics.api.util.TimelineUtil;
import com.nick22985.lib.platform.BlockPos;
import com.nick22985.lib.platform.Position;
import com.nick22985.lib.render.MeshBuilder;
import com.nick22985.lib.render.WorldLayer;
import com.nick22985.lib.text.Text;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TimelineLayer implements WorldLayer {
	private static final double OUTSET = 0.02;
	private static final float CURRENT_WIDTH = 3;
	private static final float TRAIL_WIDTH = 1.5F;
	private static final int MIN_ALPHA = 0x40;
	private static final int UPCOMING = 0x60FFFFFF;
	private static final float UPCOMING_WIDTH = 1;
	private static final int UPCOMING_LIMIT = 2048;
	private static final int BACKGROUND = 0xA8000000;
	private static final float SCALE = 1.0F;
	private static final double ITEM_INSET = 0.3;
	private static final double ITEM_HEIGHT = 0.4;
	private static final float GROUND_WIDTH = 2;
	private static final float GROUND_SCALE = 0.6F;
	private static final int GROUND_LABELS = 64;
	private static final float PICKUP_WIDTH = 2;
	private static final double PICKUP_DASH = 0.3;
	private final TimelinePlayer player;

	public TimelineLayer(TimelinePlayer player) {
		this.player = player;
	}

	@Override
	public boolean visible() {
		return this.player.active();
	}

	@Override
	public long revision() {
		return this.player.revision();
	}

	@Override
	public boolean depthTest() {
		return false;
	}

	@Override
	public void build(MeshBuilder mesh) {
		Set<BlockPos> drawn = new HashSet<>();
		List<Edit> steps = this.player.steps();
		for (int i = this.player.position(); i < steps.size() && drawn.size() < UPCOMING_LIMIT; i++) {
			Edit edit = steps.get(i);
			if (drawn.add(edit.pos())) {
				this.outline(mesh, edit, UPCOMING, UPCOMING_WIDTH);
			}
		}
		this.ground(mesh, steps);
		List<Edit> recent = this.player.recent(Math.max(1, this.player.settings().trail()));
		int count = recent.size();
		for (int i = 0; i < count; i++) {
			Edit edit = recent.get(i);
			boolean current = i == count - 1;
			int alpha = current ? 0xFF : MIN_ALPHA + (0xFF - MIN_ALPHA) * (i + 1) / count;
			int colour = alpha << 24 | EditTextUtil.colour(edit.action());
			this.outline(mesh, edit, colour, current ? CURRENT_WIDTH : TRAIL_WIDTH);
			if (current) {
				double x = edit.pos().x();
				double y = edit.pos().y();
				double z = edit.pos().z();
				String label = EditTextUtil.lead(edit, ZoneId.systemDefault(), Instant.now()) + EditTextUtil.block(edit);
				mesh.billboard(new Position(x + 0.5, y + 1.6, z + 0.5), Text.literal(label), 0xFF000000 | EditTextUtil.colour(edit.action()), BACKGROUND, SCALE);
				this.pickup(mesh, steps, colour);
			}
		}
	}

	private void ground(MeshBuilder mesh, List<Edit> steps) {
		List<Edit> lying = TimelineUtil.onGround(steps, this.player.position());
		int colour = 0xFF000000 | EditTextUtil.colour(Action.DROPPED);
		for (int i = 0; i < lying.size(); i++) {
			Edit edit = lying.get(i);
			this.outline(mesh, edit, colour, GROUND_WIDTH);
			if (i >= lying.size() - GROUND_LABELS) {
				Position above = new Position(edit.pos().x() + 0.5, edit.pos().y() + ITEM_HEIGHT + 0.3, edit.pos().z() + 0.5);
				mesh.billboard(above, Text.literal(EditTextUtil.block(edit)), colour, BACKGROUND, GROUND_SCALE);
			}
		}
	}

	private void pickup(MeshBuilder mesh, List<Edit> steps, int colour) {
		Edit drop = TimelineUtil.pickedFrom(steps, this.player.position() - 1);
		if (drop == null) {
			return;
		}
		Edit edit = steps.get(this.player.position() - 1);
		Position from = new Position(drop.pos().x() + 0.5, drop.pos().y() + ITEM_HEIGHT / 2, drop.pos().z() + 0.5);
		Position to = new Position(edit.pos().x() + 0.5, edit.pos().y() + ITEM_HEIGHT / 2, edit.pos().z() + 0.5);
		this.outline(mesh, drop, colour, TRAIL_WIDTH);
		mesh.dashed(from, to, colour, PICKUP_WIDTH, PICKUP_DASH);
	}

	private void outline(MeshBuilder mesh, Edit edit, int colour, float width) {
		double x = edit.pos().x();
		double y = edit.pos().y();
		double z = edit.pos().z();
		if (TimelineUtil.ground(edit)) {
			mesh.box(x + ITEM_INSET, y, z + ITEM_INSET, x + 1 - ITEM_INSET, y + ITEM_HEIGHT, z + 1 - ITEM_INSET, colour, width);
		} else {
			mesh.box(x - OUTSET, y - OUTSET, z - OUTSET, x + 1 + OUTSET, y + 1 + OUTSET, z + 1 + OUTSET, colour, width);
		}
	}
}
