package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.Annotation;
import com.nick22985.forensics.api.BlockId;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.SessionData;
import com.nick22985.forensics.api.TimePrecision;
import com.nick22985.lib.platform.BlockPos;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class LegacyEditsUtil {
	public static final String SOURCE = "watson";

	private LegacyEditsUtil() {
	}

	public static SessionData read(Reader reader, ZoneId zone, Function<String, BlockId> blocks, Instant imported) throws IOException {
		BufferedReader in = reader instanceof BufferedReader buffered ? buffered : new BufferedReader(reader);
		Map<String, String> header = new LinkedHashMap<>();
		header.put(SessionData.ZONE, zone.getId());
		List<Edit> edits = new ArrayList<>();
		List<Annotation> annotations = new ArrayList<>();
		List<String> warnings = new ArrayList<>();
		String line;
		int number = 0;
		while ((line = in.readLine()) != null) {
			number++;
			if (line.isBlank()) {
				continue;
			}
			try {
				if (line.startsWith("#")) {
					annotations.add(annotation(line.substring(1).split("\\|", 5), imported));
				} else {
					edits.add(edit(line.split("\\|", -1), zone, blocks));
				}
			} catch (IllegalArgumentException | DateTimeParseException e) {
				warnings.add("line " + number + ": " + e.getMessage());
			}
		}
		return new SessionData(header, edits, annotations, warnings);
	}

	private static Edit edit(String[] fields, ZoneId zone, Function<String, BlockId> blocks) {
		if (fields.length < 8) {
			throw new IllegalArgumentException("edit has " + fields.length + " fields, expected 9");
		}
		Action action = switch (fields[3].trim().toLowerCase(Locale.ROOT)) {
			case "c" -> Action.CREATED;
			case "d" -> Action.DESTROYED;
			default -> throw new IllegalArgumentException("unknown action " + fields[3]);
		};
		if (fields[2].isBlank()) {
			throw new IllegalArgumentException("edit without a player");
		}
		Instant time = LocalDate.parse(fields[0].trim()).atTime(LocalTime.parse(fields[1].trim())).atZone(zone).toInstant();
		BlockPos pos = new BlockPos(Integer.parseInt(fields[5].trim()), Integer.parseInt(fields[6].trim()), Integer.parseInt(fields[7].trim()));
		String world = fields.length > 8 ? fields[8].trim() : "";
		return new Edit(time, TimePrecision.EXACT, fields[2].trim(), action, blocks.apply(fields[4].trim()), null, pos, world, SOURCE, null);
	}

	private static Annotation annotation(String[] fields, Instant imported) {
		if (fields.length < 5) {
			throw new IllegalArgumentException("annotation has " + fields.length + " fields, expected 5");
		}
		BlockPos pos = new BlockPos(Integer.parseInt(fields[0].trim()), Integer.parseInt(fields[1].trim()), Integer.parseInt(fields[2].trim()));
		return new Annotation(pos, fields[3].trim(), imported, fields[4]);
	}
}
