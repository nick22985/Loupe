package com.nick22985.lib.render;

import com.nick22985.lib.module.RegistryKey;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public interface WorldLayer {
	RegistryKey<WorldLayer> REGISTRY = RegistryKey.of("world_layer", WorldLayer.class);

	boolean visible();

	long revision();

	void build(MeshBuilder mesh);

	default boolean depthTest() {
		return true;
	}

	default double maxDistance() {
		return 0;
	}
}
