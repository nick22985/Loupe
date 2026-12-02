package com.nick22985.forensics.api;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.util.JsonUtil;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class BlockNames {
	public static final String ALIASES = "forensics/aliases.json";
	private static final String MINECRAFT = "minecraft:";

	private final Predicate<String> known;
	private final Map<String, String> aliases;
	private final Map<String, BlockId> cache = new HashMap<>();

	public BlockNames(Predicate<String> known, Map<String, String> aliases) {
		this.known = known;
		this.aliases = Map.copyOf(aliases);
	}

	public static BlockNames fromJson(Predicate<String> known, String json) throws JsonException {
		Map<String, String> aliases = new HashMap<>();
		for (Map.Entry<String, Object> entry : JsonUtil.parseObject(json).entrySet()) {
			if (entry.getValue() instanceof String value) {
				aliases.put(entry.getKey().toLowerCase(Locale.ROOT), value);
			}
		}
		return new BlockNames(known, aliases);
	}

	public static BlockNames fromResource(Predicate<String> known) throws IOException, JsonException {
		try (InputStream in = BlockNames.class.getClassLoader().getResourceAsStream(ALIASES)) {
			if (in == null) {
				throw new IOException("Missing " + ALIASES);
			}
			return fromJson(known, new String(in.readAllBytes(), StandardCharsets.UTF_8));
		}
	}

	public BlockId resolve(String raw) {
		if (raw == null || raw.isBlank()) {
			return BlockId.unresolved("");
		}
		return this.cache.computeIfAbsent(raw, this::lookup);
	}

	private BlockId lookup(String raw) {
		String name = raw.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
		if (name.startsWith(MINECRAFT)) {
			name = name.substring(MINECRAFT.length());
		}
		int colon = name.lastIndexOf(':');
		if (colon > 0 && this.digits(name.substring(colon + 1))) {
			name = name.substring(0, colon);
		}
		if (name.indexOf(':') > 0) {
			return this.known.test(name) ? BlockId.of(name) : BlockId.unresolved(name);
		}
		if (this.known.test(MINECRAFT + name)) {
			return BlockId.of(MINECRAFT + name);
		}
		String alias = this.aliases.get(name);
		if (alias != null) {
			return BlockId.of(alias.indexOf(':') < 0 ? MINECRAFT + alias : alias);
		}
		return BlockId.unresolved(name);
	}

	private boolean digits(String text) {
		if (text.isEmpty()) {
			return false;
		}
		for (int i = 0; i < text.length(); i++) {
			if (!Character.isDigit(text.charAt(i))) {
				return false;
			}
		}
		return true;
	}
}
