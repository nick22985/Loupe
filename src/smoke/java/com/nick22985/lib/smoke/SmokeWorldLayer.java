package com.nick22985.lib.smoke;

import com.nick22985.lib.platform.BlockPos;
import com.nick22985.lib.platform.Position;
import com.nick22985.lib.render.MeshBuilder;
import com.nick22985.lib.render.WorldLayer;
import com.nick22985.lib.text.Text;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class SmokeWorldLayer implements WorldLayer {
	private final BlockPos origin;
	private final boolean depthTest;
	private volatile boolean visible = true;
	private volatile int builds;

	public SmokeWorldLayer(BlockPos origin, boolean depthTest) {
		this.origin = origin;
		this.depthTest = depthTest;
	}

	public void hide() {
		this.visible = false;
	}

	public int builds() {
		return this.builds;
	}

	@Override
	public boolean visible() {
		return this.visible;
	}

	@Override
	public long revision() {
		return 1;
	}

	@Override
	public boolean depthTest() {
		return this.depthTest;
	}

	@Override
	public void build(MeshBuilder mesh) {
		this.builds++;
		double x = this.origin.x();
		double y = this.origin.y();
		double z = this.origin.z();
		if (this.depthTest) {
			mesh.box(x - 3, y, z + 3, x - 2, y + 1, z + 4, 0xFF00FF00, 3);
			mesh.box(x + 2, y, z + 3, x + 3, y + 2, z + 4, 0xFFFFFF00, 6);
			mesh.billboard(new Position(x - 2.5, y + 1.5, z + 3.5), Text.literal("depth on"), 0xFFFFFFFF, 0x80000000, 1);
		} else {
			mesh.box(x - 0.5, y, z + 7, x + 0.5, y + 1, z + 8, 0xFFFF0000, 3);
			mesh.dashed(new Position(x - 4, y + 0.5, z + 7.5), new Position(x + 4, y + 0.5, z + 7.5), 0xFF00FFFF, 2, 0.5);
			mesh.billboard(new Position(x, y + 2.5, z + 7.5), Text.literal("Through wall"), 0xFFFF5555, 0x40000000, 1.5F);
		}
	}
}
