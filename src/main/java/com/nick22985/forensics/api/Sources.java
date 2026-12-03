package com.nick22985.forensics.api;

import com.nick22985.forensics.api.source.LogParser;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.forensics.api.source.PackException;
import com.nick22985.forensics.api.source.PackSource;
import com.nick22985.forensics.api.source.PatternPack;
import com.nick22985.forensics.api.source.ParserContext;
import com.nick22985.forensics.api.util.SessionFileUtil;
import com.nick22985.lib.log.Log;
import com.nick22985.lib.module.Registry;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class Sources {
	private static final String JSON = ".json";
	private final Registry<LogSource> registry;
	private final Path overrides;
	private final Log log;
	private final ParserContext context;
	private LogSource active;
	private LogParser parser;
	private long revision;

	public Sources(Registry<LogSource> registry, Path overrides, Log log, ParserContext context) {
		this.registry = registry;
		this.overrides = overrides;
		this.log = log;
		this.context = context;
	}

	public List<LogSource> all() {
		return this.registry.values();
	}

	public LogSource find(String id) {
		return id == null ? null : this.registry.get(id).orElse(null);
	}

	public LogSource active() {
		return this.active;
	}

	public LogParser parser() {
		return this.parser;
	}

	public ParserContext context() {
		return this.context;
	}

	public void activate(LogSource source, String server) {
		LogSource chosen = source == null ? null : this.override(source, server);
		this.active = chosen;
		this.parser = chosen == null ? null : chosen.parser(this.context);
		this.revision++;
	}

	public void deactivate() {
		if (this.active != null) {
			this.active = null;
			this.parser = null;
			this.revision++;
		}
	}

	public long revision() {
		return this.revision;
	}

	public Path serverOverride(String id, String server) {
		return this.overrides.resolve(id + "@" + SessionFileUtil.folderName(server) + JSON);
	}

	public Path overrideFile(String id, String server) {
		Path file = server == null ? null : this.serverOverride(id, server);
		if (file == null || !Files.isRegularFile(file)) {
			file = this.overrides.resolve(id + JSON);
		}
		return Files.isRegularFile(file) ? file : null;
	}

	public String packJson(LogSource bundled, String server) throws IOException {
		Path file = this.overrideFile(bundled.id(), server);
		if (file != null) {
			return Files.readString(file, StandardCharsets.UTF_8);
		}
		return PatternPack.resourceJson(PatternPack.FOLDER + bundled.id() + JSON);
	}

	public LogSource effective(LogSource bundled, String server) {
		return this.override(bundled, server);
	}

	public PatternPack saveOverride(LogSource bundled, String server, String json) throws IOException, PackException {
		PatternPack pack = PatternPack.fromJson(json);
		if (!pack.id().equals(bundled.id())) {
			throw new PackException("the id must stay " + bundled.id());
		}
		Path file = this.serverOverride(bundled.id(), server);
		Files.createDirectories(file.getParent());
		Files.writeString(file, json, StandardCharsets.UTF_8);
		this.reload(bundled, server);
		return pack;
	}

	public boolean resetOverride(LogSource bundled, String server) throws IOException {
		boolean removed = Files.deleteIfExists(this.serverOverride(bundled.id(), server));
		this.reload(bundled, server);
		return removed;
	}

	private void reload(LogSource bundled, String server) {
		if (this.active != null && this.active.id().equals(bundled.id())) {
			this.activate(bundled, server);
		} else {
			this.revision++;
		}
	}

	private LogSource override(LogSource bundled, String server) {
		Path file = this.overrideFile(bundled.id(), server);
		if (file == null) {
			return bundled;
		}
		try {
			PatternPack pack = PatternPack.fromJson(Files.readString(file, StandardCharsets.UTF_8));
			if (pack.queries().actions().isEmpty() && !bundled.pack().queries().actions().isEmpty()) {
				pack = pack.withQueries(bundled.pack().queries());
			}
			for (String failure : pack.check(bundled.pack().examples())) {
				this.log.warn(file.getFileName() + ": " + failure);
			}
			return new PackSource(pack);
		} catch (IOException | PackException e) {
			this.log.warn("Ignoring " + file + ": " + e.getMessage());
			return bundled;
		}
	}
}
