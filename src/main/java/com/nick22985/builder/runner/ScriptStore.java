package com.nick22985.builder.runner;

import com.nick22985.builder.runner.util.ScriptUtil;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class ScriptStore {
	public static final String EXTENSION = ".txt";

	private final Path root;

	public ScriptStore(Path dataDir) {
		this.root = dataDir.resolve("scripts");
	}

	public Path root() throws IOException {
		Files.createDirectories(this.root);
		return this.root;
	}

	public List<String> list() {
		List<String> names = new ArrayList<>();
		if (!Files.isDirectory(this.root)) {
			return names;
		}
		try (Stream<Path> files = Files.list(this.root)) {
			files.map(path -> path.getFileName().toString()).filter(name -> name.endsWith(EXTENSION))
				.map(name -> name.substring(0, name.length() - EXTENSION.length()))
				.sorted((a, b) -> a.toLowerCase(Locale.ROOT).compareTo(b.toLowerCase(Locale.ROOT)))
				.forEach(names::add);
		} catch (IOException ignored) {
		}
		return names;
	}

	public boolean exists(String name) {
		return Files.isRegularFile(this.path(name));
	}

	public String load(String name) throws IOException {
		return Files.readString(this.path(name), StandardCharsets.UTF_8);
	}

	public void save(String name, String script) throws IOException {
		Files.createDirectories(this.root);
		Files.writeString(this.path(name), script, StandardCharsets.UTF_8);
	}

	public void delete(String name) throws IOException {
		Files.deleteIfExists(this.path(name));
	}

	public void rename(String from, String to) throws IOException {
		Files.move(this.path(from), this.path(to));
	}

	private Path path(String name) {
		return this.root.resolve(ScriptUtil.clean(name) + EXTENSION);
	}
}
