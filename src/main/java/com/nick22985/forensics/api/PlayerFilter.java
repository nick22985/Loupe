package com.nick22985.forensics.api;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class PlayerFilter {
	private final Set<String> accepted = new LinkedHashSet<>();
	private final Set<String> hidden = new LinkedHashSet<>();
	private final Set<Action> actions = EnumSet.noneOf(Action.class);
	private final ItemList list;
	private Instant from;
	private Instant to;
	private String item;
	private String block;
	private boolean ids;
	private boolean listOnly;
	private long revision;

	public PlayerFilter() {
		this(new ItemList());
	}

	public PlayerFilter(ItemList list) {
		this.list = list;
	}

	public boolean test(Edit edit) {
		String player = this.key(edit.player());
		if (!this.accepted.isEmpty() && !this.accepted.contains(player)) {
			return false;
		}
		if (this.hidden.contains(player)) {
			return false;
		}
		if (this.ids && (edit.item() == null || !edit.item().identified())) {
			return false;
		}
		if (this.item != null && (edit.item() == null || !edit.item().matches(this.item))) {
			return false;
		}
		if (!this.actions.isEmpty() && !this.actions.contains(edit.action())) {
			return false;
		}
		if (this.block != null && !edit.block().id().equals(this.block)) {
			return false;
		}
		if (this.listOnly && !this.list.isEmpty() && !this.listed(edit)) {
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

	public void item(String item) {
		this.listOnly = false;
		this.item = item == null || item.isBlank() ? null : item.trim();
		this.revision++;
	}

	public String item() {
		return this.item;
	}

	public void ids(boolean ids) {
		this.ids = ids;
		this.revision++;
	}

	public boolean ids() {
		return this.ids;
	}

	public void actions(Collection<Action> actions) {
		this.actions.clear();
		this.actions.addAll(actions);
		this.revision++;
	}

	public Set<Action> actions() {
		return Collections.unmodifiableSet(this.actions);
	}

	public void block(String block) {
		this.listOnly = false;
		this.block = block == null || block.isBlank() ? null : block;
		this.revision++;
	}

	public String block() {
		return this.block;
	}

	public void trace(List<Edit> edits, Duration slack) {
		this.accepted.clear();
		this.actions.clear();
		for (Action action : Action.values()) {
			if (action.item()) {
				this.actions.add(action);
			}
		}
		this.add(edits);
		if (this.list.items().stream().anyMatch(edit -> edit.item() == null || !edit.item().identified())) {
			this.ids = false;
		}
		Instant oldest = this.list.items().get(0).time();
		for (Edit edit : this.list.items()) {
			if (edit.time().isBefore(oldest)) {
				oldest = edit.time();
			}
		}
		this.block = null;
		this.item = null;
		this.listOnly = true;
		this.from = oldest.minus(slack);
		this.to = null;
		this.revision++;
	}

	public int add(List<Edit> edits) {
		this.revision++;
		return this.list.add(edits);
	}

	public void remove(Edit edit) {
		this.list.remove(edit);
		if (this.list.isEmpty()) {
			this.listOnly = false;
		}
		this.revision++;
	}

	public void clearList() {
		this.list.clear();
		this.listOnly = false;
		this.revision++;
	}

	public List<Edit> list() {
		return this.list.items();
	}

	public boolean listed(Edit edit) {
		return this.list.listed(edit);
	}

	public void listOnly(boolean listOnly) {
		this.listOnly = listOnly && !this.list.isEmpty();
		this.revision++;
	}

	public boolean listOnly() {
		return this.listOnly;
	}

	public long revision() {
		return this.revision + this.list.revision();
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
