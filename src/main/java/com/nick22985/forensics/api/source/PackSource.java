package com.nick22985.forensics.api.source;

import com.nick22985.lib.command.CommandService;
import java.io.IOException;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class PackSource implements LogSource {
	private final PatternPack pack;

	public PackSource(PatternPack pack) {
		this.pack = pack;
	}

	public static PackSource fromResource(String path) throws IOException, PackException {
		return new PackSource(PatternPack.fromResource(path));
	}

	@Override
	public String id() {
		return this.pack.id();
	}

	@Override
	public String displayName() {
		return this.pack.name();
	}

	@Override
	public boolean detect(CommandService commands) {
		for (String root : this.pack.commands()) {
			if (commands.serverKnows(root)) {
				return true;
			}
		}
		return false;
	}

	@Override
	public LogParser parser(ParserContext context) {
		return new PackParser(this.pack, context);
	}

	@Override
	public QueryTemplates queries() {
		return this.pack.queries();
	}

	@Override
	public PatternPack pack() {
		return this.pack;
	}
}
