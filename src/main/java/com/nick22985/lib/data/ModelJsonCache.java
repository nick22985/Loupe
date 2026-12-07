package com.nick22985.lib.data;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.platform.ResourceService;
import com.nick22985.lib.util.JsonUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class ModelJsonCache {
	private final ResourceService resources;
	private final Map<String, Optional<Map<String, Object>>> json = new HashMap<>();
	private final Map<String, Map<Integer, Object>> dispatch = new HashMap<>();

	public ModelJsonCache(ResourceService resources) {
		this.resources = resources;
	}

	public ResourceService resources() {
		return this.resources;
	}

	public Map<String, Object> json(String id) {
		return this.json.computeIfAbsent(id, this::parse).orElse(null);
	}

	public Map<Integer, Object> dispatch(String id, Function<String, Map<Integer, Object>> index) {
		return this.dispatch.computeIfAbsent(id, index);
	}

	private Optional<Map<String, Object>> parse(String id) {
		String text = this.resources.read(id);
		if (text == null) {
			return Optional.empty();
		}
		try {
			return Optional.of(JsonUtil.parseObject(text));
		} catch (JsonException e) {
			return Optional.empty();
		}
	}
}
