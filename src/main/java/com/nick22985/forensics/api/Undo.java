package com.nick22985.forensics.api;

import com.nick22985.lib.text.Text;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class Undo {
	public static final int LIMIT = 20;
	private final Deque<UndoStep> steps = new ArrayDeque<>();
	private long revision;

	public void push(Text label, Runnable restore) {
		this.steps.push(new UndoStep(label, restore));
		while (this.steps.size() > LIMIT) {
			this.steps.removeLast();
		}
		this.revision++;
	}

	public Text undo() {
		UndoStep step = this.steps.poll();
		if (step == null) {
			return null;
		}
		step.restore().run();
		this.revision++;
		return step.label();
	}

	public Text peek() {
		UndoStep step = this.steps.peek();
		return step == null ? null : step.label();
	}

	public int size() {
		return this.steps.size();
	}

	public void clear() {
		this.steps.clear();
		this.revision++;
	}

	public long revision() {
		return this.revision;
	}

	public int removePlayer(Session session, String player, Text label) {
		List<Edit> edits = List.copyOf(session.store().player(player));
		int removed = session.store().removePlayer(player);
		if (removed > 0) {
			this.push(label, () -> session.store().addAll(edits));
		}
		return removed;
	}

	public boolean remove(Session session, Edit edit, Text label) {
		boolean removed = session.store().remove(edit);
		if (removed) {
			this.push(label, () -> session.store().add(edit));
		}
		return removed;
	}

	public void clear(Session session, Text label) {
		List<Edit> edits = List.copyOf(session.store().edits());
		List<Annotation> notes = List.copyOf(session.annotations().list());
		session.store().clear();
		session.annotations().clear();
		if (!edits.isEmpty() || !notes.isEmpty()) {
			this.push(label, () -> {
				session.store().addAll(edits);
				this.restoreNotes(session, notes);
			});
		}
	}

	public boolean hide(Session session, String player, Text label) {
		boolean changed = session.filter().hide(player);
		if (changed) {
			this.push(label, () -> session.filter().show(player));
		}
		return changed;
	}

	public void clearAccepted(Session session, Text label) {
		Set<String> accepted = new LinkedHashSet<>(session.filter().accepted());
		session.filter().clearAccepted();
		if (!accepted.isEmpty()) {
			this.push(label, () -> {
				for (String player : accepted) {
					session.filter().accept(player);
				}
			});
		}
	}

	public boolean removeNote(Session session, int index, Text label) {
		List<Annotation> notes = List.copyOf(session.annotations().list());
		boolean removed = session.annotations().remove(index);
		if (removed) {
			this.push(label, () -> this.restoreNotes(session, notes));
		}
		return removed;
	}

	public void clearNotes(Session session, Text label) {
		List<Annotation> notes = List.copyOf(session.annotations().list());
		session.annotations().clear();
		if (!notes.isEmpty()) {
			this.push(label, () -> this.restoreNotes(session, notes));
		}
	}

	private void restoreNotes(Session session, List<Annotation> notes) {
		List<Annotation> current = new ArrayList<>(session.annotations().list());
		session.annotations().clear();
		for (Annotation note : notes) {
			session.annotations().add(note);
		}
		for (Annotation note : current) {
			if (!notes.contains(note)) {
				session.annotations().add(note);
			}
		}
	}
}
