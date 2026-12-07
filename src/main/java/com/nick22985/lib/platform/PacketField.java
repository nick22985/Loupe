package com.nick22985.lib.platform;

import java.util.List;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public record PacketField(String name, String value, List<PacketField> children) {
	public static PacketField of(String name, String value) {
		return new PacketField(name, value, List.of());
	}

	public boolean node() {
		return !this.children.isEmpty();
	}
}
