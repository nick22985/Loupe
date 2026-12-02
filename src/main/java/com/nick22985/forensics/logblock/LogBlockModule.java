package com.nick22985.forensics.logblock;

import com.nick22985.forensics.api.util.PackUtil;
import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class LogBlockModule implements Module {
	public static final String SOURCE = "logblock";

	@Override
	public String id() {
		return "forensics-logblock";
	}

	@Override
	public List<String> dependencies() {
		return List.of("forensics");
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		PackUtil.registerBundled(ctx, SOURCE);
	}
}
