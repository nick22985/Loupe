package com.nick22985.designer;

import com.nick22985.designer.export.PaperExport;
import com.nick22985.designer.export.SourceFile;
import com.nick22985.designer.model.Design;
import com.nick22985.designer.util.ExportUtil;
import com.nick22985.designer.util.PartJsonUtil;
import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.util.JsonUtil;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class DesignStore {
	private static final String EXTENSION = ".json";

	private final Path root;
	private Design current;

	public DesignStore(Path root) {
		this.root = root;
	}

	public Path designs() {
		return this.root.resolve("designs");
	}

	public Path exports() {
		return this.root.resolve("exports");
	}

	public Design current() {
		if (this.current == null) {
			try {
				this.current = this.read(this.root.resolve("current" + EXTENSION));
			} catch (IOException | JsonException e) {
				this.current = Design.of();
			}
		}
		return this.current;
	}

	public void current(Design design) {
		this.current = design;
	}

	public void saveCurrent() throws IOException {
		if (this.current != null) {
			this.write(this.root.resolve("current" + EXTENSION), this.current);
		}
	}

	public List<String> list() {
		List<String> names = new ArrayList<>();
		if (!Files.isDirectory(this.designs())) {
			return names;
		}
		try (Stream<Path> files = Files.list(this.designs())) {
			files.map(path -> path.getFileName().toString()).filter(name -> name.endsWith(EXTENSION)).sorted().forEach(name -> names.add(name.substring(0, name.length() - EXTENSION.length())));
		} catch (IOException ignored) {
		}
		return names;
	}

	public Design load(String file) throws IOException, JsonException {
		return this.read(this.designs().resolve(file + EXTENSION));
	}

	public String save(Design design) throws IOException {
		String file = ExportUtil.fileName(design.name());
		this.write(this.designs().resolve(file + EXTENSION), design);
		return file;
	}

	public Path exportDatapack(Design design) throws IOException {
		Path folder = this.exports().resolve("data").resolve(ExportUtil.namespace(design.name())).resolve("dialog");
		Path file = folder.resolve(ExportUtil.path(design.name()) + EXTENSION);
		Files.createDirectories(file.getParent());
		Files.writeString(file, ExportUtil.dialogJson(design), StandardCharsets.UTF_8);
		return file;
	}

	public Path exportPaper(Design design, PaperExport export) throws IOException {
		Path folder = this.exports().resolve("paper").resolve(ExportUtil.fileName(design.name()));
		Files.createDirectories(folder);
		try (Stream<Path> files = Files.list(folder)) {
			for (Path old : files.filter(path -> path.toString().endsWith(".java") || path.getFileName().toString().equals("WARNINGS.txt")).toList()) {
				Files.delete(old);
			}
		}
		for (SourceFile file : export.files()) {
			Files.writeString(folder.resolve(file.name()), file.content(), StandardCharsets.UTF_8);
		}
		if (!export.warnings().isEmpty()) {
			Files.writeString(folder.resolve("WARNINGS.txt"), String.join(System.lineSeparator(), export.warnings()) + System.lineSeparator(), StandardCharsets.UTF_8);
		}
		return folder;
	}

	private Design read(Path path) throws IOException, JsonException {
		return PartJsonUtil.decode(JsonUtil.parseObject(Files.readString(path, StandardCharsets.UTF_8)));
	}

	private void write(Path path, Design design) throws IOException {
		Files.createDirectories(path.getParent());
		Files.writeString(path, JsonUtil.pretty(PartJsonUtil.encode(design)), StandardCharsets.UTF_8);
	}
}
