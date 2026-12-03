package com.nick22985.forensics.timeline;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.util.EditTextUtil;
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
			BlockPos pos = steps.get(i).pos();
			if (drawn.add(pos)) {
				mesh.box(pos.x() - OUTSET, pos.y() - OUTSET, pos.z() - OUTSET, pos.x() + 1 + OUTSET, pos.y() + 1 + OUTSET, pos.z() + 1 + OUTSET, UPCOMING, UPCOMING_WIDTH);
			}
		}
		List<Edit> recent = this.player.recent(Math.max(1, this.player.settings().trail()));
		int count = recent.size();
		for (int i = 0; i < count; i++) {
			Edit edit = recent.get(i);
			boolean current = i == count - 1;
			int alpha = current ? 0xFF : MIN_ALPHA + (0xFF - MIN_ALPHA) * (i + 1) / count;
			int colour = alpha << 24 | EditTextUtil.colour(edit.action());
			double x = edit.pos().x();
			double y = edit.pos().y();
			double z = edit.pos().z();
			mesh.box(x - OUTSET, y - OUTSET, z - OUTSET, x + 1 + OUTSET, y + 1 + OUTSET, z + 1 + OUTSET, colour, current ? CURRENT_WIDTH : TRAIL_WIDTH);
			if (current) {
				String label = EditTextUtil.when(edit, ZoneId.systemDefault(), Instant.now()) + " " + edit.player() + " " + EditTextUtil.symbol(edit.action()) + EditTextUtil.block(edit);
				mesh.billboard(new Position(x + 0.5, y + 1.6, z + 0.5), Text.literal(label), 0xFF000000 | EditTextUtil.colour(edit.action()), BACKGROUND, SCALE);
			}
		}
	}
}
