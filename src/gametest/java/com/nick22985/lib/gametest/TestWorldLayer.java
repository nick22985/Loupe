package com.nick22985.lib.gametest;

import com.nick22985.lib.platform.Position;
import com.nick22985.lib.render.MeshBuilder;
import com.nick22985.lib.render.WorldLayer;
import com.nick22985.lib.text.Text;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TestWorldLayer implements WorldLayer {
	private final boolean depthTest;
	private volatile boolean visible = true;
	private volatile int builds;

	public TestWorldLayer(boolean depthTest) {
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
		if (this.depthTest) {
			mesh.box(-3, -60, 3, -2, -59, 4, 0xFF00FF00, 3);
			mesh.box(2, -60, 3, 3, -58, 4, 0xFFFFFF00, 6);
			mesh.billboard(new Position(-2.5, -58.5, 3.5), Text.literal("depth on"), 0xFFFFFFFF, 0x80000000, 1);
		} else {
			mesh.box(-0.5, -60, 7, 0.5, -59, 8, 0xFFFF0000, 3);
			mesh.dashed(new Position(-4, -59.5, 7.5), new Position(4, -59.5, 7.5), 0xFF00FFFF, 2, 0.5);
			mesh.billboard(new Position(0, -57.5, 7.5), Text.literal("Through wall"), 0xFFFF5555, 0x40000000, 1.5F);
		}
	}
}
