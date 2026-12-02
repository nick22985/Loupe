package com.nick22985.forensics.api;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class Selection {
	private Session session;
	private Edit edit;
	private long revision;

	public void select(Session session, Edit edit) {
		this.session = session;
		this.edit = edit;
		this.revision++;
	}

	public void clear() {
		if (this.edit != null) {
			this.session = null;
			this.edit = null;
			this.revision++;
		}
	}

	public Session session() {
		return this.session;
	}

	public Edit edit() {
		return this.edit != null && this.session.store().contains(this.edit) ? this.edit : null;
	}

	public Edit previous() {
		Edit edit = this.edit();
		return edit == null ? null : this.session.store().previous(edit);
	}

	public Edit next() {
		Edit edit = this.edit();
		return edit == null ? null : this.session.store().next(edit);
	}

	public boolean step(int direction) {
		Edit target = direction < 0 ? this.previous() : this.next();
		if (target == null) {
			return false;
		}
		this.select(this.session, target);
		return true;
	}

	public long revision() {
		return this.revision;
	}
}
