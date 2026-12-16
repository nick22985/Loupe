package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.Annotation;
import com.nick22985.forensics.api.BlockId;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.EditItem;
import com.nick22985.forensics.api.SessionData;
import com.nick22985.forensics.api.TimePrecision;
import com.nick22985.lib.platform.BlockPos;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class SessionFileUtil {
	public static final String MAGIC = "forensics-session";
	public static final int VERSION = 2;
	public static final String EXTENSION = ".fsn";
	private static final String UNRESOLVED = "?";

	private SessionFileUtil() {
	}

	public static void write(Writer out, Map<String, String> header, Collection<Edit> edits, Collection<Annotation> annotations) throws IOException {
		out.write("# " + MAGIC + " " + VERSION + "\n");
		for (Map.Entry<String, String> entry : header.entrySet()) {
			if (entry.getValue() != null) {
				out.write("# " + entry.getKey() + " " + entry.getValue().replace('\n', ' ') + "\n");
			}
		}
		for (Edit edit : edits) {
			List<String> fields = new ArrayList<>(Arrays.asList(edit.time().toString(), edit.precision().serializedName(), edit.player(), String.valueOf(edit.action().code()), block(edit.block()), block(edit.replacedBy()),
				String.valueOf(edit.pos().x()), String.valueOf(edit.pos().y()), String.valueOf(edit.pos().z()), edit.world(), edit.source(), edit.extra()));
			if (edit.item() != null) {
				fields.add(edit.itemName());
				fields.add(String.join("\n", edit.item().lines()));
			}
			out.write(line("E", fields.toArray(String[]::new)));
		}
		for (Annotation annotation : annotations) {
			out.write(line("A", String.valueOf(annotation.pos().x()), String.valueOf(annotation.pos().y()), String.valueOf(annotation.pos().z()), annotation.world(), annotation.created().toString(), annotation.text()));
		}
	}

	public static SessionData read(Reader reader) throws IOException {
		BufferedReader in = reader instanceof BufferedReader buffered ? buffered : new BufferedReader(reader);
		Map<String, String> header = new LinkedHashMap<>();
		List<Edit> edits = new ArrayList<>();
		List<Annotation> annotations = new ArrayList<>();
		List<String> warnings = new ArrayList<>();
		String line;
		int number = 0;
		boolean versioned = false;
		while ((line = in.readLine()) != null) {
			number++;
			if (line.isBlank()) {
				continue;
			}
			if (line.startsWith("#")) {
				String body = line.substring(1).trim();
				int space = body.indexOf(' ');
				String key = space < 0 ? body : body.substring(0, space);
				String value = space < 0 ? "" : body.substring(space + 1).trim();
				if (key.equals(MAGIC)) {
					versioned = true;
					if (!value.equals(String.valueOf(VERSION))) {
						warnings.add("line " + number + ": file version " + value + ", reading as " + VERSION);
					}
				} else if (!key.isEmpty()) {
					header.put(key, value);
				}
				continue;
			}
			List<String> fields = split(line);
			try {
				switch (fields.get(0)) {
					case "E" -> edits.add(edit(fields));
					case "A" -> annotations.add(annotation(fields));
					default -> warnings.add("line " + number + ": unknown record " + fields.get(0));
				}
			} catch (IllegalArgumentException | IndexOutOfBoundsException | DateTimeParseException e) {
				warnings.add("line " + number + ": " + e.getMessage());
			}
		}
		if (!versioned) {
			warnings.add("missing \"# " + MAGIC + "\" header");
		}
		return new SessionData(header, edits, annotations, warnings);
	}

	public static String folderName(String server) {
		String folder = server.replace(':', '_').replaceAll("[^A-Za-z0-9_.-]", "_");
		return folder.startsWith(".") ? "_" + folder : folder;
	}

	public static String escape(String value) {
		if (value == null) {
			return "";
		}
		StringBuilder out = new StringBuilder(value.length());
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			switch (c) {
				case '\\' -> out.append("\\\\");
				case '|' -> out.append("\\|");
				case '\n' -> out.append("\\n");
				case '\r' -> out.append("\\r");
				default -> out.append(c);
			}
		}
		return out.toString();
	}

	public static List<String> split(String line) {
		List<String> fields = new ArrayList<>();
		StringBuilder field = new StringBuilder();
		for (int i = 0; i < line.length(); i++) {
			char c = line.charAt(i);
			if (c == '\\' && i + 1 < line.length()) {
				char next = line.charAt(++i);
				field.append(next == 'n' ? '\n' : next == 'r' ? '\r' : next);
			} else if (c == '|') {
				fields.add(field.toString());
				field.setLength(0);
			} else {
				field.append(c);
			}
		}
		fields.add(field.toString());
		return fields;
	}

	private static String line(String record, String... fields) {
		StringBuilder out = new StringBuilder(record);
		for (String field : fields) {
			out.append('|').append(escape(field));
		}
		return out.append('\n').toString();
	}

	private static String block(BlockId block) {
		if (block == null) {
			return "";
		}
		return block.resolved() ? block.id() : UNRESOLVED + block.id();
	}

	private static BlockId block(String text) {
		if (text.isEmpty()) {
			return null;
		}
		return text.startsWith(UNRESOLVED) ? BlockId.unresolved(text.substring(1)) : BlockId.of(text);
	}

	private static Edit edit(List<String> fields) {
		if (fields.size() < 13) {
			throw new IllegalArgumentException("edit has " + (fields.size() - 1) + " fields, expected 12");
		}
		TimePrecision precision = TimePrecision.byName(fields.get(2));
		if (precision == null) {
			throw new IllegalArgumentException("unknown precision " + fields.get(2));
		}
		Action action = fields.get(4).length() == 1 ? Action.byCode(fields.get(4).charAt(0)) : null;
		if (action == null) {
			throw new IllegalArgumentException("unknown action " + fields.get(4));
		}
		BlockId block = block(fields.get(5));
		if (block == null || fields.get(3).isEmpty()) {
			throw new IllegalArgumentException("edit without a player or block");
		}
		BlockPos pos = new BlockPos(Integer.parseInt(fields.get(7)), Integer.parseInt(fields.get(8)), Integer.parseInt(fields.get(9)));
		return new Edit(Instant.parse(fields.get(1)), precision, fields.get(3), action, block, block(fields.get(6)), pos, fields.get(10), fields.get(11), empty(fields.get(12)), item(fields));
	}

	private static Annotation annotation(List<String> fields) {
		if (fields.size() < 7) {
			throw new IllegalArgumentException("annotation has " + (fields.size() - 1) + " fields, expected 6");
		}
		BlockPos pos = new BlockPos(Integer.parseInt(fields.get(1)), Integer.parseInt(fields.get(2)), Integer.parseInt(fields.get(3)));
		return new Annotation(pos, fields.get(4), Instant.parse(fields.get(5)), fields.get(6));
	}

	private static EditItem item(List<String> fields) {
		if (fields.size() < 15 || fields.get(13).isEmpty() && fields.get(14).isEmpty()) {
			return null;
		}
		return new EditItem(empty(fields.get(13)), fields.get(14).isEmpty() ? List.of() : List.of(fields.get(14).split("\n")));
	}

	private static String empty(String value) {
		return value.isEmpty() ? null : value;
	}
}
