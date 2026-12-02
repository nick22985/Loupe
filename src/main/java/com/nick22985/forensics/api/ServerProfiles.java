package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.SessionFileUtil;
import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.util.JsonUtil;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ServerProfiles {
	private final Path root;
	private final Map<String, ServerProfile> cache = new HashMap<>();
	private final List<Consumer<String>> listeners = new ArrayList<>();
	private long revision;

	public ServerProfiles(Path root) {
		this.root = root;
	}

	public Path path(String server) {
		return this.root.resolve(SessionFileUtil.folderName(server) + ".json");
	}

	public boolean exists(String server) {
		return Files.isRegularFile(this.path(server));
	}

	public ServerProfile get(String server) {
		if (server == null) {
			return ServerProfile.defaults();
		}
		return this.cache.computeIfAbsent(server, this::read);
	}

	public void reload(String server) {
		this.cache.remove(server);
	}

	public void onChange(Consumer<String> listener) {
		this.listeners.add(listener);
	}

	public void save(String server, ServerProfile profile) throws IOException {
		ServerProfile before = this.get(server);
		Path path = this.path(server);
		Files.createDirectories(path.getParent());
		Files.writeString(path, JsonUtil.pretty(profile.toJson()), StandardCharsets.UTF_8);
		this.cache.put(server, profile);
		this.revision++;
		if (!before.equals(profile)) {
			for (Consumer<String> listener : List.copyOf(this.listeners)) {
				listener.accept(server);
			}
		}
	}

	public long revision() {
		return this.revision;
	}

	private ServerProfile read(String server) {
		Path path = this.path(server);
		if (!Files.isRegularFile(path)) {
			return ServerProfile.defaults();
		}
		try {
			return ServerProfile.fromJson(JsonUtil.parseObject(Files.readString(path, StandardCharsets.UTF_8)));
		} catch (IOException | JsonException e) {
			return ServerProfile.defaults();
		}
	}
}
