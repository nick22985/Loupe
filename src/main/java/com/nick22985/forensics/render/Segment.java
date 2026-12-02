package com.nick22985.forensics.render;

import com.nick22985.lib.platform.Position;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record Segment(Position from, Position to) {
	public double length() {
		double dx = this.to.x() - this.from.x();
		double dy = this.to.y() - this.from.y();
		double dz = this.to.z() - this.from.z();
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	public Position middle() {
		return new Position((this.from.x() + this.to.x()) / 2, (this.from.y() + this.to.y()) / 2, (this.from.z() + this.to.z()) / 2);
	}
}
