package com.nick22985.designer.template;

import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class Scope {
	public static final Scope EMPTY = new Scope(null, null, null);

	private final String name;
	private final Object value;
	private final Scope parent;

	private Scope(String name, Object value, Scope parent) {
		this.name = name;
		this.value = value;
		this.parent = parent;
	}

	public static Scope of(Object data) {
		return new Scope(null, data, null);
	}

	public Scope with(String name, Object value) {
		return new Scope(name, value, this);
	}

	public int size() {
		return this.value instanceof Map ? ((Map<?, ?>) this.value).size() : 0;
	}

	public Object get(String path) {
		String[] segments = path.split("\\.");
		Object current = this.lookup(segments[0]);
		for (int i = 1; i < segments.length && current != null; i++) {
			current = TemplateUtil.child(current, segments[i]);
		}
		return current;
	}

	private Object lookup(String key) {
		for (Scope scope = this; scope != null; scope = scope.parent) {
			if (scope.name == null) {
				Object found = scope.value instanceof Map ? ((Map<?, ?>) scope.value).get(key) : null;
				if (found != null) {
					return found;
				}
			} else if (scope.name.equals(key)) {
				return scope.value;
			}
		}
		return null;
	}
}
