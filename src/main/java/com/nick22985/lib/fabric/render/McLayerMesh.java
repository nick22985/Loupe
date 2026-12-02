package com.nick22985.lib.fabric.render;

import com.nick22985.lib.render.Mesh;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record McLayerMesh(long revision, Mesh mesh, boolean depthTest, double maxDistance) {
	public McLayerMesh with(boolean depthTest, double maxDistance) {
		return depthTest == this.depthTest && maxDistance == this.maxDistance ? this : new McLayerMesh(this.revision, this.mesh, depthTest, maxDistance);
	}
}
