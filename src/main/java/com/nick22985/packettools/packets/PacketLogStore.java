package com.nick22985.packettools.packets;

import com.nick22985.lib.json.JsonException;
import com.nick22985.packettools.packets.util.PacketLogFileUtil;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PacketLogStore {
	public static final String EXTENSION = ".json";
	private static final String TEXT = ".txt";
	private static final String MARKDOWN = ".md";

	private final Path root;

	public PacketLogStore(Path dataDir) {
		this.root = dataDir.resolve("logs");
	}

	public Path root() {
		return this.root;
	}

	public List<String> list() {
		List<String> names = new ArrayList<>();
		if (!Files.isDirectory(this.root)) {
			return names;
		}
		try (Stream<Path> files = Files.list(this.root)) {
			files.filter(path -> path.getFileName().toString().endsWith(EXTENSION)).sorted(Comparator.comparingLong((Path path) -> this.modified(path)).reversed()).forEach(path -> {
				String name = path.getFileName().toString();
				names.add(name.substring(0, name.length() - EXTENSION.length()));
			});
		} catch (IOException ignored) {
		}
		return names;
	}

	public long modified(String name) {
		return this.modified(this.root.resolve(name + EXTENSION));
	}

	private long modified(Path path) {
		try {
			return Files.getLastModifiedTime(path).toMillis();
		} catch (IOException e) {
			return 0L;
		}
	}

	public String save(String name, SavedLog log) throws IOException {
		String file = PacketLogFileUtil.clean(name);
		Files.createDirectories(this.root);
		Files.writeString(this.root.resolve(file + EXTENSION), PacketLogFileUtil.write(log), StandardCharsets.UTF_8);
		return file;
	}

	public Path exportText(String name, SavedLog log) throws IOException {
		Path path = this.root.resolve(PacketLogFileUtil.clean(name) + TEXT);
		Files.createDirectories(this.root);
		Files.writeString(path, PacketLogFileUtil.text(log), StandardCharsets.UTF_8);
		return path;
	}

	public Path exportAgent(String name, String report) throws IOException {
		Path path = this.root.resolve(PacketLogFileUtil.clean(name) + MARKDOWN);
		Files.createDirectories(this.root);
		Files.writeString(path, report, StandardCharsets.UTF_8);
		return path;
	}

	public SavedLog load(String name) throws IOException, JsonException {
		return this.read(this.root.resolve(name + EXTENSION));
	}

	public SavedLog read(Path path) throws IOException, JsonException {
		return PacketLogFileUtil.read(Files.readString(path, StandardCharsets.UTF_8));
	}
}
