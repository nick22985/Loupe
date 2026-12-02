package com.nick22985.forensics.coreprotect;

import com.nick22985.forensics.api.util.PackUtil;
import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class CoreProtectModule implements Module {
	public static final String SOURCE = "coreprotect";

	@Override
	public String id() {
		return "forensics-coreprotect";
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
