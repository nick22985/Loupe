package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.ItemUtil;
import com.nick22985.forensics.api.util.SessionFileUtil;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/13/26 for NBT-Editor
 */
public final class ItemList {
	private final List<Edit> items = new ArrayList<>();
	private Runnable listener = () -> {
	};
	private long revision;

	public void listener(Runnable listener) {
		this.listener = listener;
	}

	public int add(List<Edit> edits) {
		int added = 0;
		for (Edit edit : edits) {
			if (this.items.stream().noneMatch(entry -> sameItem(entry, edit))) {
				this.items.add(edit);
				added++;
			}
		}
		this.changed();
		return added;
	}

	public void remove(Edit edit) {
		this.items.removeIf(entry -> sameItem(entry, edit));
		this.changed();
	}

	public void clear() {
		this.items.clear();
		this.changed();
	}

	public List<Edit> items() {
		return Collections.unmodifiableList(this.items);
	}

	public boolean isEmpty() {
		return this.items.isEmpty();
	}

	public boolean listed(Edit edit) {
		return this.items.stream().anyMatch(target -> same(target, edit));
	}

	public long revision() {
		return this.revision;
	}

	public void load(Path path) throws IOException {
		if (!Files.isRegularFile(path)) {
			return;
		}
		try (Reader in = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			this.items.clear();
			this.items.addAll(SessionFileUtil.read(in).edits());
		}
		this.revision++;
	}

	public void save(Path path) throws IOException {
		Files.createDirectories(path.getParent());
		Path temp = path.resolveSibling(path.getFileName() + ".tmp");
		try (Writer out = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
			SessionFileUtil.write(out, Map.of(), this.items, List.of());
		}
		Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
	}

	private void changed() {
		this.revision++;
		this.listener.run();
	}

	private static boolean same(Edit target, Edit edit) {
		return target.block().id().equals(edit.block().id()) && ItemUtil.matches(target.item(), edit.item());
	}

	private static boolean sameItem(Edit first, Edit second) {
		return first.block().id().equals(second.block().id()) && ItemUtil.same(first.item(), second.item());
	}
}
