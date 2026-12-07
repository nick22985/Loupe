package com.nick22985.designer.glyph;

import com.nick22985.lib.platform.ResourceService;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class FontStub implements ResourceService {
	private final Map<String, List<String>> files;

	public FontStub(Map<String, List<String>> files) {
		this.files = files;
	}

	@Override
	public String read(String id) {
		List<String> all = this.readAll(id);
		return all.isEmpty() ? null : all.get(0);
	}

	@Override
	public byte[] bytes(String id) {
		String file = this.read(id);
		return file == null ? null : file.getBytes(StandardCharsets.UTF_8);
	}

	@Override
	public List<String> readAll(String id) {
		return this.files.getOrDefault(id, List.of());
	}

	@Override
	public List<String> list(String folder) {
		List<String> out = new ArrayList<>();
		for (String id : this.files.keySet()) {
			if (id.substring(id.indexOf(':') + 1).startsWith(folder + "/")) {
				out.add(id);
			}
		}
		return out;
	}

	@Override
	public String pack(String id) {
		return null;
	}

	@Override
	public List<String> packs() {
		return List.of();
	}
}
