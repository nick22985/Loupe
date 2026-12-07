package com.nick22985.designer.export;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class DataType {
	public static final DataType STRING = new DataType(DataKind.STRING, null, null);
	public static final DataType BOOLEAN = new DataType(DataKind.BOOLEAN, null, null);
	public static final DataType INT = new DataType(DataKind.INT, null, null);
	public static final DataType LONG = new DataType(DataKind.LONG, null, null);
	public static final DataType DOUBLE = new DataType(DataKind.DOUBLE, null, null);
	public static final DataType OBJECT = new DataType(DataKind.OBJECT, null, null);

	private final DataKind kind;
	private final DataType element;
	private final DataRecord record;

	private DataType(DataKind kind, DataType element, DataRecord record) {
		this.kind = kind;
		this.element = element;
		this.record = record;
	}

	public static DataType list(DataType element) {
		return new DataType(DataKind.LIST, element == null ? OBJECT : element, null);
	}

	public static DataType of(DataRecord record) {
		return new DataType(DataKind.RECORD, null, record);
	}

	public DataKind kind() {
		return this.kind;
	}

	public DataType element() {
		return this.element;
	}

	public DataRecord record() {
		return this.record;
	}

	public boolean numeric() {
		return this.kind == DataKind.INT || this.kind == DataKind.LONG || this.kind == DataKind.DOUBLE;
	}

	public boolean primitive() {
		return this.numeric() || this.kind == DataKind.BOOLEAN;
	}

	public String java() {
		switch (this.kind) {
			case BOOLEAN:
				return "boolean";
			case INT:
				return "int";
			case LONG:
				return "long";
			case DOUBLE:
				return "double";
			default:
				return this.boxed();
		}
	}

	public String boxed() {
		switch (this.kind) {
			case STRING:
				return "String";
			case BOOLEAN:
				return "Boolean";
			case INT:
				return "Integer";
			case LONG:
				return "Long";
			case DOUBLE:
				return "Double";
			case LIST:
				return "List<" + this.element.boxed() + ">";
			case RECORD:
				return this.record.name();
			default:
				return "Object";
		}
	}
}
