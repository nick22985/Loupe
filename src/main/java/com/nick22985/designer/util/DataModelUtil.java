package com.nick22985.designer.util;

import com.nick22985.designer.export.CodeWriter;
import com.nick22985.designer.export.DataKind;
import com.nick22985.designer.export.DataModel;
import com.nick22985.designer.export.DataRecord;
import com.nick22985.designer.export.DataType;
import com.nick22985.designer.template.TemplateUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class DataModelUtil {
	private DataModelUtil() {
	}

	public static DataModel infer(Map<?, ?> data, String root, Set<String> taken) {
		List<DataRecord> records = new ArrayList<>();
		DataRecord record = DataModelUtil.record(root, taken, records);
		DataModelUtil.fill(record, data, taken, records);
		for (DataRecord each : records) {
			for (Map.Entry<String, DataType> field : each.fields().entrySet()) {
				if (field.getValue() == null) {
					field.setValue(DataType.OBJECT);
				}
			}
		}
		return new DataModel(record, records);
	}

	private static DataRecord record(String name, Set<String> taken, List<DataRecord> records) {
		DataRecord record = new DataRecord(JavaSourceUtil.unique(name, taken));
		records.add(record);
		return record;
	}

	private static void fill(DataRecord record, Map<?, ?> map, Set<String> taken, List<DataRecord> records) {
		for (Map.Entry<?, ?> entry : map.entrySet()) {
			String key = String.valueOf(entry.getKey());
			DataType existing = record.field(key);
			DataType type = DataModelUtil.type(entry.getValue(), existing, JavaSourceUtil.type(key), JavaSourceUtil.singular(key), taken, records);
			record.field(key, DataModelUtil.merge(existing, type));
		}
	}

	private static DataType type(Object value, DataType existing, String name, String singular, Set<String> taken, List<DataRecord> records) {
		if (value == null) {
			return null;
		}
		if (value instanceof Boolean) {
			return DataType.BOOLEAN;
		}
		if (value instanceof Integer) {
			return DataType.INT;
		}
		if (value instanceof Long) {
			return DataType.LONG;
		}
		if (value instanceof Number) {
			return DataType.DOUBLE;
		}
		if (value instanceof String) {
			return DataType.STRING;
		}
		if (value instanceof Map) {
			DataRecord target = existing != null && existing.kind() == DataKind.RECORD ? existing.record() : DataModelUtil.record(name, taken, records);
			DataModelUtil.fill(target, (Map<?, ?>) value, taken, records);
			return DataType.of(target);
		}
		if (value instanceof List) {
			DataType element = existing != null && existing.kind() == DataKind.LIST && existing.element().kind() != DataKind.OBJECT ? existing.element() : null;
			for (Object item : (List<?>) value) {
				element = DataModelUtil.merge(element, DataModelUtil.type(item, element, singular, singular, taken, records));
			}
			return DataType.list(element);
		}
		return DataType.OBJECT;
	}

	public static DataType merge(DataType a, DataType b) {
		if (a == null) {
			return b;
		}
		if (b == null || a == b) {
			return a;
		}
		if (a.kind() == b.kind()) {
			if (a.kind() == DataKind.LIST) {
				return DataType.list(DataModelUtil.merge(a.element().kind() == DataKind.OBJECT ? null : a.element(), b.element().kind() == DataKind.OBJECT ? null : b.element()));
			}
			if (a.kind() == DataKind.RECORD) {
				return a.record() == b.record() ? a : DataType.OBJECT;
			}
			return a;
		}
		if (a.numeric() && b.numeric()) {
			return a.kind() == DataKind.DOUBLE || b.kind() == DataKind.DOUBLE ? DataType.DOUBLE : DataType.LONG;
		}
		return DataType.OBJECT;
	}

	public static String source(DataRecord record, boolean root, Map<?, ?> data) {
		CodeWriter out = new CodeWriter();
		boolean lists = false;
		List<String> components = new ArrayList<>();
		for (Map.Entry<String, DataType> field : record.fields().entrySet()) {
			lists |= field.getValue().kind() == DataKind.LIST;
			components.add(field.getValue().java() + " " + record.member(field.getKey()));
		}
		String sample = root ? DataModelUtil.value(data, DataType.of(record), 2) : "";
		if (lists || sample.contains("List.of(")) {
			out.line("import java.util.List;");
			out.blank();
		}
		String header = "public record " + record.name() + "(" + String.join(", ", components) + ")";
		if (!root) {
			out.line(header + " {");
			out.line("}");
			return out.toString();
		}
		out.open(header);
		out.open("public static " + record.name() + " sample()");
		out.line("return " + sample + ";");
		out.close();
		out.close();
		return out.toString();
	}

	private static String value(Object value, DataType type, int depth) {
		switch (type.kind()) {
			case STRING:
				return value == null ? "null" : JavaSourceUtil.quote(TemplateUtil.format(value));
			case BOOLEAN:
				return String.valueOf(Boolean.TRUE.equals(value));
			case INT:
				return value instanceof Number ? String.valueOf(((Number) value).intValue()) : "0";
			case LONG:
				return (value instanceof Number ? ((Number) value).longValue() : 0) + "L";
			case DOUBLE:
				return value instanceof Number ? String.valueOf(((Number) value).doubleValue()) : "0.0";
			case LIST:
				if (!(value instanceof List) || ((List<?>) value).isEmpty()) {
					return "List.of()";
				}
				List<String> items = new ArrayList<>();
				for (Object item : (List<?>) value) {
					items.add(DataModelUtil.value(item, type.element(), depth + 1));
				}
				if (type.element().kind() != DataKind.RECORD && type.element().kind() != DataKind.LIST) {
					return "List.of(" + String.join(", ", items) + ")";
				}
				String indent = "\t".repeat(depth + 1);
				return "List.of(\n" + indent + String.join(",\n" + indent, items) + "\n" + "\t".repeat(depth) + ")";
			case RECORD:
				if (!(value instanceof Map)) {
					return "null";
				}
				Map<?, ?> map = (Map<?, ?>) value;
				List<String> args = new ArrayList<>();
				for (Map.Entry<String, DataType> field : type.record().fields().entrySet()) {
					args.add(DataModelUtil.value(map.get(field.getKey()), field.getValue(), depth));
				}
				return "new " + type.record().name() + "(" + String.join(", ", args) + ")";
			default:
				if (value instanceof String) {
					return JavaSourceUtil.quote((String) value);
				}
				return value instanceof Number || value instanceof Boolean ? String.valueOf(value) : "null";
		}
	}
}
