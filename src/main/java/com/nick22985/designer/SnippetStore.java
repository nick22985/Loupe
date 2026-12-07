package com.nick22985.designer;

import com.nick22985.designer.glyph.GlyphLibrary;
import com.nick22985.designer.glyph.Layout;
import com.nick22985.designer.glyph.LayoutJsonUtil;
import com.nick22985.designer.glyph.Piece;
import com.nick22985.designer.util.ExportUtil;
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
public final class SnippetStore {
	private static final String EXTENSION = ".json";

	private final Path root;

	public SnippetStore(Path dataDir) {
		this.root = dataDir.resolve("snippets");
	}

	public List<String> list() {
		List<String> names = new ArrayList<>();
		if (!Files.isDirectory(this.root)) {
			return names;
		}
		try (Stream<Path> files = Files.list(this.root)) {
			files.map(path -> path.getFileName().toString()).filter(name -> name.endsWith(EXTENSION)).sorted().forEach(name -> names.add(name.substring(0, name.length() - EXTENSION.length())));
		} catch (IOException ignored) {
		}
		return names;
	}

	public Layout load(String name, GlyphLibrary library) throws IOException {
		return LayoutJsonUtil.read(Files.readString(this.root.resolve(name + EXTENSION), StandardCharsets.UTF_8), library);
	}

	public String save(String name, List<Piece> pieces) throws IOException {
		String file = ExportUtil.fileName(name);
		Files.createDirectories(this.root);
		Files.writeString(this.root.resolve(file + EXTENSION), LayoutJsonUtil.write(pieces, 0), StandardCharsets.UTF_8);
		return file;
	}

	public void delete(String name) throws IOException {
		Files.deleteIfExists(this.root.resolve(name + EXTENSION));
	}
}
