package com.nick22985.designer.export;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class CodeScope {
	private final String name;
	private final String expr;
	private final DataType type;
	private final CodeScope parent;
	private boolean used;

	private CodeScope(String name, String expr, DataType type, CodeScope parent) {
		this.name = name;
		this.expr = expr;
		this.type = type;
		this.parent = parent;
	}

	public static CodeScope root(String expr, DataType type) {
		return new CodeScope(null, expr, type, null);
	}

	public CodeScope with(String name, String expr, DataType type) {
		return new CodeScope(name, expr, type, this);
	}

	public boolean used() {
		return this.used;
	}

	public CodeValue resolve(String path) {
		String[] segments = path.split("\\.");
		CodeValue current = this.lookup(segments[0]);
		for (int i = 1; i < segments.length && current != null; i++) {
			current = current.child(segments[i]);
		}
		return current;
	}

	private CodeValue lookup(String key) {
		for (CodeScope scope = this; scope != null; scope = scope.parent) {
			if (scope.name == null) {
				CodeValue found = scope.type == null ? null : new CodeValue(scope.expr, scope.type).child(key);
				if (found != null) {
					return found;
				}
			} else if (scope.name.equals(key)) {
				scope.used = true;
				return new CodeValue(scope.expr, scope.type);
			}
		}
		return null;
	}
}
