package com.nick22985.forensics.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class Annotations {
	private final List<Annotation> list = new ArrayList<>();
	private long revision;

	public void add(Annotation annotation) {
		this.list.add(annotation);
		this.revision++;
	}

	public boolean remove(int index) {
		if (index < 0 || index >= this.list.size()) {
			return false;
		}
		this.list.remove(index);
		this.revision++;
		return true;
	}

	public boolean set(int index, Annotation annotation) {
		if (index < 0 || index >= this.list.size()) {
			return false;
		}
		this.list.set(index, annotation);
		this.revision++;
		return true;
	}

	public void clear() {
		if (!this.list.isEmpty()) {
			this.list.clear();
			this.revision++;
		}
	}

	public List<Annotation> list() {
		return Collections.unmodifiableList(this.list);
	}

	public int size() {
		return this.list.size();
	}

	public long revision() {
		return this.revision;
	}
}
