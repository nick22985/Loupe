package com.nick22985.forensics.api;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record BlockId(String id, boolean resolved) {
	public static BlockId of(String id) {
		return new BlockId(id, true);
	}

	public static BlockId unresolved(String raw) {
		return new BlockId(raw, false);
	}

	public String path() {
		int colon = this.id.indexOf(':');
		return colon < 0 ? this.id : this.id.substring(colon + 1);
	}

	@Override
	public String toString() {
		return this.id;
	}
}
