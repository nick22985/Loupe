package com.nick22985.lib.render;

import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record Mesh(double originX, double originY, double originZ, List<LineBatch> lines, List<Billboard> billboards) {
	public static final Mesh EMPTY = new Mesh(0, 0, 0, List.of(), List.of());

	public boolean empty() {
		return this.lines.isEmpty() && this.billboards.isEmpty();
	}
}
