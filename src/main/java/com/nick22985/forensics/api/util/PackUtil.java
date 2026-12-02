package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.forensics.api.source.PackException;
import com.nick22985.forensics.api.source.PackSource;
import com.nick22985.forensics.api.source.PatternPack;
import com.nick22985.lib.module.ModuleContext;
import java.io.IOException;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class PackUtil {
	private PackUtil() {
	}

	public static void registerBundled(ModuleContext ctx, String id) {
		String path = PatternPack.FOLDER + id + ".json";
		try {
			PackSource source = PackSource.fromResource(path);
			ctx.register(LogSource.REGISTRY, source.id(), source);
		} catch (IOException | PackException e) {
			ctx.log().warn("Couldn't load " + path + ": " + e.getMessage());
		}
	}
}
