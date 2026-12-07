package com.nick22985.lib.platform;

import java.util.List;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public record PacketMessage(long time, boolean incoming, String name, List<PacketField> fields, PacketBundle bundle) {
	public boolean detailed() {
		return this.fields != null;
	}

	public boolean bundled() {
		return this.bundle != null;
	}

	public int bundleId() {
		return this.bundle == null ? 0 : this.bundle.id();
	}

	public boolean bundleHeader() {
		return this.bundle != null && this.bundle.header();
	}
}
