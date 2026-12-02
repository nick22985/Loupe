package com.nick22985.forensics.api;

import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class Cursor {
	private final Sessions sessions;
	private final Selection selection;

	public Cursor(Sessions sessions, Selection selection) {
		this.sessions = sessions;
		this.selection = selection;
	}

	public List<Edit> visible() {
		Session session = this.sessions.active();
		return session == null ? List.of() : session.visible();
	}

	public int index() {
		Edit edit = this.selection.edit();
		return edit == null ? -1 : this.visible().indexOf(edit);
	}

	public boolean select(int number) {
		Session session = this.sessions.active();
		List<Edit> visible = this.visible();
		if (session == null || number < 1 || number > visible.size()) {
			return false;
		}
		this.selection.select(session, visible.get(number - 1));
		return true;
	}

	public boolean step(int direction) {
		Session session = this.sessions.active();
		List<Edit> visible = this.visible();
		if (session == null || visible.isEmpty()) {
			return false;
		}
		int index = this.index();
		int target = index < 0 ? (direction < 0 ? visible.size() - 1 : 0) : index + direction;
		if (target < 0 || target >= visible.size()) {
			return false;
		}
		this.selection.select(session, visible.get(target));
		return true;
	}
}
