package com.nick22985.designer.export;

import com.nick22985.designer.util.JavaSourceUtil;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class DataRecord {
	private final String name;
	private final Map<String, DataType> fields = new LinkedHashMap<>();
	private final Map<String, String> members = new LinkedHashMap<>();
	private final Set<String> taken = new HashSet<>();

	public DataRecord(String name) {
		this.name = name;
	}

	public String name() {
		return this.name;
	}

	public Map<String, DataType> fields() {
		return this.fields;
	}

	public DataType field(String key) {
		return this.fields.get(key);
	}

	public void field(String key, DataType type) {
		if (!this.members.containsKey(key)) {
			this.members.put(key, JavaSourceUtil.unique(JavaSourceUtil.member(key), this.taken));
		}
		this.fields.put(key, type);
	}

	public String member(String key) {
		return this.members.get(key);
	}
}
