package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.TimeUtil;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ServerClock {
	private ZoneId configured;
	private ZoneOffset probed;
	private boolean probing;

	public void configure(String timezone) {
		this.configured = TimeUtil.zone(timezone);
	}

	public ZoneId zone() {
		if (this.probing) {
			return ZoneOffset.UTC;
		}
		if (this.configured != null) {
			return this.configured;
		}
		return this.probed != null ? this.probed : ZoneId.systemDefault();
	}

	public boolean automatic() {
		return this.configured == null;
	}

	public ZoneOffset probed() {
		return this.probed;
	}

	public void probed(ZoneOffset offset) {
		this.probed = offset;
	}

	public boolean probing() {
		return this.probing;
	}

	public void probing(boolean probing) {
		this.probing = probing;
	}

	public void reset() {
		this.configured = null;
		this.probed = null;
		this.probing = false;
	}
}
