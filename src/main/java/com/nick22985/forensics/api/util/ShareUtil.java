package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.Annotation;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.SessionData;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collection;
import java.util.Map;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ShareUtil {
	public static final String PREFIX = "FSN2:";
	public static final int MAX_DECODED = 64 * 1024 * 1024;

	private ShareUtil() {
	}

	public static String encode(Map<String, String> header, Collection<Edit> edits, Collection<Annotation> annotations) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (Writer out = new OutputStreamWriter(new DeflaterOutputStream(bytes, new Deflater(Deflater.BEST_COMPRESSION)), StandardCharsets.UTF_8)) {
			SessionFileUtil.write(out, header, edits, annotations);
		}
		return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());
	}

	public static boolean looksLikeCode(String text) {
		return text != null && text.strip().startsWith(PREFIX);
	}

	public static SessionData decode(String code) throws IOException {
		if (!looksLikeCode(code)) {
			throw new IOException("Not a Forensics share code");
		}
		byte[] compressed;
		try {
			compressed = Base64.getUrlDecoder().decode(code.strip().substring(PREFIX.length()).replaceAll("\\s+", ""));
		} catch (IllegalArgumentException e) {
			throw new IOException("The share code is damaged", e);
		}
		if (inflatedSize(compressed) > MAX_DECODED) {
			throw new IOException("The share code is too large");
		}
		try (InputStreamReader in = new InputStreamReader(new InflaterInputStream(new ByteArrayInputStream(compressed)), StandardCharsets.UTF_8)) {
			return SessionFileUtil.read(in);
		}
	}

	private static long inflatedSize(byte[] compressed) throws IOException {
		Inflater inflater = new Inflater();
		try {
			inflater.setInput(compressed);
			byte[] buffer = new byte[8192];
			long total = 0;
			while (!inflater.finished()) {
				int read = inflater.inflate(buffer);
				if (read == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
					throw new IOException("The share code is cut short");
				}
				total += read;
				if (total > MAX_DECODED) {
					return total;
				}
			}
			return total;
		} catch (DataFormatException e) {
			throw new IOException("The share code is damaged", e);
		} finally {
			inflater.end();
		}
	}
}
