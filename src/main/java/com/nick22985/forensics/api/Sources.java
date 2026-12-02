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

	private LogSource override(LogSource bundled, String server) {
		Path file = server == null ? null : this.overrides.resolve(bundled.id() + "@" + SessionFileUtil.folderName(server) + ".json");
		if (file == null || !Files.isRegularFile(file)) {
			file = this.overrides.resolve(bundled.id() + ".json");
		}
		if (!Files.isRegularFile(file)) {
			return bundled;
		}
		try {
			PatternPack pack = PatternPack.fromJson(Files.readString(file, StandardCharsets.UTF_8));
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
