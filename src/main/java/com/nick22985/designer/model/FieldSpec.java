package com.nick22985.designer.model;

import java.util.List;
import java.util.function.Predicate;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record FieldSpec(String key, FieldType type, Object fallback, List<String> choices, Predicate<Part> visible, boolean rebuilds) {
	public static FieldSpec of(String key, FieldType type, Object fallback) {
		return new FieldSpec(key, type, fallback, List.of(), part -> true, false);
	}

	public static FieldSpec choice(String key, String fallback, List<String> choices) {
		return new FieldSpec(key, FieldType.CHOICE, fallback, List.copyOf(choices), part -> true, true);
	}

	public FieldSpec when(Predicate<Part> visible) {
		return new FieldSpec(this.key, this.type, this.fallback, this.choices, visible, this.rebuilds);
	}

	public FieldSpec structural() {
		return new FieldSpec(this.key, this.type, this.fallback, this.choices, this.visible, true);
	}
}
