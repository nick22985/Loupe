package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.CsvUtil;
import com.nick22985.forensics.api.util.DiffUtil;
import com.nick22985.forensics.api.util.LegacyEditsUtil;
import com.nick22985.forensics.api.util.ShareUtil;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class SessionArchive {
	public static final String CSV = ".csv";
	private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm");
	private final Sessions sessions;
	private final SessionFiles files;
	private final ServerClock clock;
	private final BlockNames names;

	public SessionArchive(Sessions sessions, SessionFiles files, ServerClock clock, BlockNames names) {
		this.sessions = sessions;
		this.files = files;
		this.clock = clock;
		this.names = names;
	}

	public SessionFiles files() {
		return this.files;
	}

	public int edits(String server) {
		int edits = 0;
		for (Session session : this.sessions.sessionsOf(server)) {
			edits += session.store().size();
		}
		return edits;
	}

	public String defaultName(String server) {
		Edit first = null;
		for (Session session : this.sessions.sessionsOf(server)) {
			for (Edit edit : session.store().edits()) {
				if (first == null || edit.time().isBefore(first.time())) {
					first = edit;
				}
			}
		}
		String player = first == null ? "session" : first.player().replaceAll("[^A-Za-z0-9_-]", "_");
		return player + "-" + STAMP.format(Instant.now().atZone(ZoneId.systemDefault()));
	}

	public int save(String server, String name) throws IOException {
		Map<String, String> header = new LinkedHashMap<>();
		header.put(SessionData.SERVER, server);
		header.put(SessionData.ZONE, this.clock.zone().getId());
		this.files.save(server, name, header, this.sessions.sessionsOf(server));
		return this.edits(server);
	}

	public SessionData load(String server, String name, boolean replace) throws IOException {
		SessionData data = this.files.load(server, name);
		this.merge(server, data, replace);
		return data;
	}

	public SessionData importLegacy(String server, Path path) throws IOException {
		SessionData data;
		try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			data = LegacyEditsUtil.read(reader, this.clock.zone(), this.names::resolve, Instant.now());
		}
		this.merge(server, data, false);
		return data;
	}

	public Path export(String server, String name) throws IOException {
		List<Edit> edits = new ArrayList<>();
		for (Session session : this.sessions.sessionsOf(server)) {
			edits.addAll(session.store().edits());
		}
		edits.sort(Comparator.comparing(Edit::time));
		Path path = this.files.folder(server).resolve(name + CSV);
		Files.createDirectories(path.getParent());
		try (Writer out = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
			CsvUtil.write(out, edits);
		}
		return path;
	}

	public String shareCode(String server) throws IOException {
		List<Edit> edits = new ArrayList<>();
		List<Annotation> annotations = new ArrayList<>();
		for (Session session : this.sessions.sessionsOf(server)) {
			edits.addAll(session.store().edits());
			annotations.addAll(session.annotations().list());
		}
		edits.sort(Comparator.comparing(Edit::time));
		Map<String, String> header = new LinkedHashMap<>();
		header.put(SessionData.ZONE, this.clock.zone().getId());
		return ShareUtil.encode(header, edits, annotations);
	}

	public SessionData importCode(String server, String code, boolean replace) throws IOException {
		SessionData data = ShareUtil.decode(code);
		this.merge(server, data, replace);
		return data;
	}

	public List<Edit> current(String server) {
		List<Edit> edits = new ArrayList<>();
		for (Session session : this.sessions.sessionsOf(server)) {
			edits.addAll(session.store().edits());
		}
		return edits;
	}

	public SessionDiff diff(String server, String older, String newer) throws IOException {
		List<Edit> before = this.files.load(server, older).edits();
		List<Edit> after = newer == null ? this.current(server) : this.files.load(server, newer).edits();
		return DiffUtil.diff(before, after);
	}

	public void isolate(String server, List<Edit> edits) {
		this.sessions.clear(server);
		this.sessions.addAll(server, edits);
	}

	public void merge(String server, SessionData data, boolean replace) {
		if (replace) {
			this.sessions.clear(server);
		}
		this.sessions.addAll(server, data.edits());
		for (Annotation annotation : data.annotations()) {
			this.sessions.annotate(server, annotation);
		}
	}
}
