package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.JsonFieldUtil;
import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.util.JsonUtil;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class OreKinds {
	public static final String RESOURCE = "forensics/ores.json";
	private final List<OreKind> kinds;
	private final Map<String, OreKind> byBlock = new HashMap<>();

	public OreKinds(List<OreKind> kinds) {
		this.kinds = List.copyOf(kinds);
		for (OreKind kind : this.kinds) {
			for (String block : kind.blocks()) {
				this.byBlock.putIfAbsent(block, kind);
			}
		}
	}

	public static OreKinds fromJson(String json) throws JsonException {
		List<OreKind> kinds = new ArrayList<>();
		for (Map<String, Object> entry : JsonFieldUtil.objects(JsonUtil.parseObject(json), "kinds")) {
			Set<String> blocks = new LinkedHashSet<>();
			for (String block : JsonFieldUtil.strings(entry, "blocks")) {
				blocks.add(block.contains(":") ? block : "minecraft:" + block);
			}
			kinds.add(new OreKind(JsonFieldUtil.string(entry, "id", "ore"), (int) JsonFieldUtil.number(entry, "priority", 99), Set.copyOf(blocks)));
		}
		return new OreKinds(kinds);
	}

	public static OreKinds fromResource() throws IOException, JsonException {
		try (InputStream in = OreKinds.class.getClassLoader().getResourceAsStream(RESOURCE)) {
			if (in == null) {
				throw new IOException("Missing " + RESOURCE);
			}
			return fromJson(new String(in.readAllBytes(), StandardCharsets.UTF_8));
		}
	}

	public List<OreKind> all() {
		return this.kinds;
	}

	public OreKind kind(BlockId block) {
		return block == null ? null : this.byBlock.get(block.id());
	}

	public OreKind find(String id) {
		for (OreKind kind : this.kinds) {
			if (kind.id().equalsIgnoreCase(id)) {
				return kind;
			}
		}
		return null;
	}
}
