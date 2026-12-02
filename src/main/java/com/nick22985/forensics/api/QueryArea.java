package com.nick22985.forensics.api;

import com.nick22985.lib.platform.BlockPos;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class QueryArea {
	private BlockPos centre;
	private int radius;
	private String dimension;
	private long revision;

	public void set(BlockPos centre, int radius, String dimension) {
		this.centre = centre;
		this.radius = radius;
		this.dimension = dimension;
		this.revision++;
	}

	public boolean clear() {
		if (this.centre == null) {
			return false;
		}
		this.centre = null;
		this.dimension = null;
		this.revision++;
		return true;
	}

	public boolean active() {
		return this.centre != null;
	}

	public BlockPos centre() {
		return this.centre;
	}

	public int radius() {
		return this.radius;
	}

	public String dimension() {
		return this.dimension;
	}

	public boolean contains(BlockPos pos) {
		return this.centre != null && Math.abs(pos.x() - this.centre.x()) <= this.radius && Math.abs(pos.y() - this.centre.y()) <= this.radius && Math.abs(pos.z() - this.centre.z()) <= this.radius;
	}

	public long revision() {
		return this.revision;
	}
}
