package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.SessionFileUtil;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class SessionFiles {
	private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_][A-Za-z0-9_.-]{0,63}");

	private final Path root;

	public SessionFiles(Path root) {
		this.root = root;
	}

	public Path root() {
		return this.root;
	}

	public boolean validName(String name) {
		return name != null && NAME.matcher(name).matches();
	}

	public Path folder(String server) {
		return this.root.resolve(SessionFileUtil.folderName(server));
	}

	public Path path(String server, String name) {
		if (!this.validName(name)) {
			throw new IllegalArgumentException("Invalid session name: " + name);
		}
		return this.folder(server).resolve(name + SessionFileUtil.EXTENSION);
	}

	public boolean exists(String server, String name) {
		return this.validName(name) && Files.isRegularFile(this.path(server, name));
	}

	public void save(String server, String name, Map<String, String> header, Collection<Session> sessions) throws IOException {
		Path path = this.path(server, name);
		Files.createDirectories(path.getParent());
		List<Edit> edits = new ArrayList<>();
		List<Annotation> annotations = new ArrayList<>();
		for (Session session : sessions) {
			edits.addAll(session.store().edits());
			annotations.addAll(session.annotations().list());
		}
		edits.sort((a, b) -> a.time().compareTo(b.time()));
		Path temp = path.resolveSibling(path.getFileName() + ".tmp");
		try (Writer out = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
			SessionFileUtil.write(out, header, edits, annotations);
		}
		Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
	}

	public SessionData load(String server, String name) throws IOException {
		try (Reader in = Files.newBufferedReader(this.path(server, name), StandardCharsets.UTF_8)) {
			return SessionFileUtil.read(in);
		}
	}

	public List<String> list(String server, String prefix) throws IOException {
		List<String> names = new ArrayList<>();
		for (Path file : this.files(server)) {
			String name = this.name(file);
			if (prefix == null || name.startsWith(prefix)) {
				names.add(name);
			}
		}
		names.sort(String.CASE_INSENSITIVE_ORDER);
		return names;
	}

	public boolean delete(String server, String name) throws IOException {
		return this.validName(name) && Files.deleteIfExists(this.path(server, name));
	}

	public int deletePrefix(String server, String prefix) throws IOException {
		int removed = 0;
		for (String name : this.list(server, prefix)) {
			if (this.delete(server, name)) {
				removed++;
			}
		}
		return removed;
	}

	public int expire(String server, Instant before) throws IOException {
		int removed = 0;
		for (Path file : this.files(server)) {
			if (Files.getLastModifiedTime(file).toInstant().isBefore(before) && Files.deleteIfExists(file)) {
				removed++;
			}
		}
		return removed;
	}

	private List<Path> files(String server) throws IOException {
		List<Path> files = new ArrayList<>();
		Path folder = this.folder(server);
		if (!Files.isDirectory(folder)) {
			return files;
		}
		try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder, "*" + SessionFileUtil.EXTENSION)) {
			for (Path file : stream) {
				if (Files.isRegularFile(file) && this.validName(this.name(file))) {
					files.add(file);
				}
			}
		}
		return files;
	}

	private String name(Path file) {
		String name = file.getFileName().toString();
		return name.substring(0, name.length() - SessionFileUtil.EXTENSION.length());
	}
}
