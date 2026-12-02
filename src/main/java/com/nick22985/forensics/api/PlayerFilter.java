package com.nick22985.forensics.api;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class PlayerFilter {
	private final Set<String> accepted = new LinkedHashSet<>();
	private final Set<String> hidden = new LinkedHashSet<>();
	private Instant from;
	private Instant to;
	private long revision;

	public boolean test(Edit edit) {
		String player = this.key(edit.player());
		if (!this.accepted.isEmpty() && !this.accepted.contains(player)) {
			return false;
		}
		if (this.hidden.contains(player)) {
			return false;
		}
		if (this.from != null && edit.time().isBefore(this.from)) {
			return false;
		}
		return this.to == null || !edit.time().isAfter(this.to);
	}

	public boolean accept(String player) {
		return this.changed(this.accepted.add(this.key(player)));
	}

	public boolean unaccept(String player) {
		return this.changed(this.accepted.remove(this.key(player)));
	}

	public void clearAccepted() {
		if (!this.accepted.isEmpty()) {
			this.accepted.clear();
			this.revision++;
		}
	}

	public boolean accepted(String player) {
		return this.accepted.contains(this.key(player));
	}

	public Set<String> accepted() {
		return Collections.unmodifiableSet(this.accepted);
	}

	public boolean hide(String player) {
		return this.changed(this.hidden.add(this.key(player)));
	}

	public boolean show(String player) {
		return this.changed(this.hidden.remove(this.key(player)));
	}

	public boolean hidden(String player) {
		return this.hidden.contains(this.key(player));
	}

	public void window(Instant from, Instant to) {
		this.from = from;
		this.to = to;
		this.revision++;
	}

	public void clearWindow() {
		if (this.from != null || this.to != null) {
			this.window(null, null);
		}
	}

	public Instant from() {
		return this.from;
	}

	public Instant to() {
		return this.to;
	}

	public long revision() {
		return this.revision;
	}

	private boolean changed(boolean changed) {
		if (changed) {
			this.revision++;
		}
		return changed;
	}

	private String key(String player) {
		return player.toLowerCase(Locale.ROOT);
	}
}
