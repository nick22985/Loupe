package com.nick22985.forensics.api;

import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class Session {
	private final SessionKey key;
	private final EditStore store = new EditStore();
	private final Annotations annotations = new Annotations();
	private final PlayerFilter filter;
	private List<Edit> visible = List.of();
	private long visibleRevision = -1;

	public Session(SessionKey key) {
		this(key, new ItemList());
	}

	public Session(SessionKey key, ItemList list) {
		this.key = key;
		this.filter = new PlayerFilter(list);
	}

	public SessionKey key() {
		return this.key;
	}

	public EditStore store() {
		return this.store;
	}

	public Annotations annotations() {
		return this.annotations;
	}

	public PlayerFilter filter() {
		return this.filter;
	}

	public List<Edit> visible() {
		long revision = this.store.revision() + this.filter.revision();
		if (revision != this.visibleRevision) {
			List<Edit> out = new ArrayList<>();
			for (Edit edit : this.store.edits()) {
				if (this.filter.test(edit)) {
					out.add(edit);
				}
			}
			this.visible = List.copyOf(out);
			this.visibleRevision = revision;
		}
		return this.visible;
	}

	public long revision() {
		return this.store.revision() + this.annotations.revision() + this.filter.revision();
	}
}
