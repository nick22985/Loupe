package com.nick22985.forensics.api.source;

import com.nick22985.lib.command.CommandService;
import com.nick22985.lib.module.RegistryKey;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public interface LogSource {
	RegistryKey<LogSource> REGISTRY = RegistryKey.of("forensics_source", LogSource.class);

	String id();

	String displayName();

	boolean detect(CommandService commands);

	LogParser parser(ParserContext context);

	QueryTemplates queries();

	PatternPack pack();
}
