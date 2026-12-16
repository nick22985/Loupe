package com.nick22985.packettools.connections;

import com.nick22985.lib.platform.ConnectionEvent;
import com.nick22985.lib.text.Text;

/**
 * @author nick22985 Created on 12/15/26 for NBT-Editor
 */
public record ConnectionRow(ConnectionEvent event, String origin, Text warning) {
	public boolean warned() {
		return this.warning != null;
	}
}
