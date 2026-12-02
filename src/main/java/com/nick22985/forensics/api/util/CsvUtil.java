package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.BlockId;
import com.nick22985.forensics.api.Edit;
import java.io.IOException;
import java.io.Writer;
import java.util.Collection;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class CsvUtil {
	public static final String HEADER = "time,precision,player,action,block,replaced_by,x,y,z,world,source,extra";

	private CsvUtil() {
	}

	public static void write(Writer out, Collection<Edit> edits) throws IOException {
		out.write(HEADER + "\r\n");
		for (Edit edit : edits) {
			out.write(row(edit.time().toString(), edit.precision().serializedName(), edit.player(), edit.action().name().toLowerCase(Locale.ROOT), block(edit.block()), block(edit.replacedBy()),
				String.valueOf(edit.pos().x()), String.valueOf(edit.pos().y()), String.valueOf(edit.pos().z()), edit.world(), edit.source(), edit.extra()));
		}
	}

	public static String quote(String value) {
		if (value == null) {
			return "";
		}
		boolean special = value.indexOf(',') >= 0 || value.indexOf('"') >= 0 || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0;
		return special ? "\"" + value.replace("\"", "\"\"") + "\"" : value;
	}

	private static String row(String... fields) {
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < fields.length; i++) {
			if (i > 0) {
				out.append(',');
			}
			out.append(quote(fields[i]));
		}
		return out.append("\r\n").toString();
	}

	private static String block(BlockId block) {
		return block == null ? "" : block.id();
	}
}
