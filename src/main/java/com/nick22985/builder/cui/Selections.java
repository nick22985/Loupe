package com.nick22985.builder.cui;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class Selections {
	private final Map<String, Region> multi = new LinkedHashMap<>();
	private Region main;
	private Region active;
	private String dimension;
	private boolean protocol;
	private long revision;

	public Region main() {
		return this.main;
	}

	public Region main(Shape shape) {
		this.main = new Region(shape);
		this.touch();
		return this.main;
	}

	public Region mainOf(Shape shape) {
		return this.main != null && this.main.shape() == shape ? this.main : this.main(shape);
	}

	public void clearMain() {
		this.main = null;
		this.touch();
	}

	public Region active() {
		return this.active;
	}

	public void multi(String id, Shape shape) {
		if (shape == null) {
			this.multi.remove(id);
			this.active = null;
		} else {
			this.active = new Region(shape);
			this.multi.put(id, this.active);
		}
		this.touch();
	}

	public void clearMulti() {
		this.multi.clear();
		this.active = null;
		this.touch();
	}

	public Collection<Region> multis() {
		return this.multi.values();
	}

	public void clear() {
		this.clearShapes();
		this.protocol = false;
	}

	public void clearShapes() {
		this.main = null;
		this.clearMulti();
	}

	public String dimension() {
		return this.dimension;
	}

	public void dimension(String dimension) {
		this.dimension = dimension;
	}

	public boolean protocol() {
		return this.protocol;
	}

	public void protocol(boolean protocol) {
		this.protocol = protocol;
	}

	public boolean empty() {
		return (this.main == null || this.main.empty()) && this.multi.isEmpty();
	}

	public long revision() {
		return this.revision;
	}

	public void touch() {
		this.revision++;
	}
}
