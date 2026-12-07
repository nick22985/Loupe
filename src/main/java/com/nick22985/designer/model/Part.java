package com.nick22985.designer.model;

import com.nick22985.lib.text.Text;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class Part {
	private final PartKind kind;
	private final Map<String, Object> values;

	public Part(PartKind kind) {
		this(kind, new LinkedHashMap<>());
	}

	private Part(PartKind kind, Map<String, Object> values) {
		this.kind = kind;
		this.values = values;
	}

	public PartKind kind() {
		return this.kind;
	}

	public Object get(String key) {
		Object value = this.values.get(key);
		if (value != null) {
			return value;
		}
		FieldSpec spec = this.kind.field(key);
		return spec == null ? null : spec.fallback();
	}

	public Part set(String key, Object value) {
		if (value == null) {
			this.values.remove(key);
		} else {
			this.values.put(key, value);
		}
		return this;
	}

	public boolean has(String key) {
		return this.values.containsKey(key);
	}

	public Text text(String key) {
		Object value = this.get(key);
		return value instanceof Text ? (Text) value : Text.EMPTY;
	}

	public String string(String key) {
		Object value = this.get(key);
		return value == null ? "" : value.toString();
	}

	public int integer(String key) {
		Object value = this.get(key);
		return value instanceof Number ? ((Number) value).intValue() : 0;
	}

	public double decimal(String key) {
		Object value = this.get(key);
		return value instanceof Number ? ((Number) value).doubleValue() : 0.0;
	}

	public boolean bool(String key) {
		Object value = this.get(key);
		return value instanceof Boolean && (Boolean) value;
	}

	public boolean is(String key, String value) {
		return value.equals(this.string(key));
	}

	public Part copy() {
		return new Part(this.kind, new LinkedHashMap<>(this.values));
	}
}
