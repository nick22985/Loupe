package com.nick22985.lib.util;

import com.nick22985.lib.platform.ResourceService;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
final class MapResourceService implements ResourceService {
	private final Map<String, String> files;
	private final Map<String, Integer> reads = new HashMap<>();

	MapResourceService(Map<String, String> files) {
		this.files = files;
	}

	@Override
	public String read(String id) {
		this.reads.merge(id, 1, Integer::sum);
		return this.files.get(id);
	}

	int reads(String id) {
		return this.reads.getOrDefault(id, 0);
	}

	@Override
	public byte[] bytes(String id) {
		String file = this.read(id);
		return file == null ? null : file.getBytes(StandardCharsets.UTF_8);
	}

	@Override
	public List<String> readAll(String id) {
		String file = this.files.get(id);
		return file == null ? List.of() : List.of(file);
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
		return this.files.containsKey(id) ? "file/" + id.substring(0, id.indexOf(':')) + ".zip" : null;
	}

	@Override
	public List<String> packs() {
		return List.of();
	}
}
