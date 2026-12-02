package com.nick22985.lib.hook;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public abstract class CancellableEvent {
	private boolean cancelled;

	public void cancel() {
		this.cancelled = true;
	}

	public boolean cancelled() {
		return this.cancelled;
	}
}
