package com.nick22985.designer.export;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record CodeValue(String expr, DataType type) {
	public CodeValue child(String segment) {
		DataType type = this.type;
		switch (type.kind()) {
			case RECORD:
				DataType field = type.record().field(segment);
				return field == null ? null : new CodeValue(this.expr + "." + type.record().member(segment) + "()", field);
			case LIST:
				if ("size".equals(segment)) {
					return new CodeValue(this.expr + ".size()", DataType.INT);
				}
				return segment.matches("\\d{1,9}") ? new CodeValue(this.expr + ".get(" + Integer.parseInt(segment) + ")", type.element()) : null;
			case STRING:
				return "size".equals(segment) ? new CodeValue(this.expr + ".length()", DataType.INT) : null;
			default:
				return null;
		}
	}
}
