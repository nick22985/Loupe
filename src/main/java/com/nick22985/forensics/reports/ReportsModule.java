package com.nick22985.forensics.reports;

import com.nick22985.forensics.api.Reports;
import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ReportsModule implements Module {
	@Override
	public String id() {
		return "forensics-reports";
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
		ReportWriter writer = new ReportWriter(ctx);
		ctx.services().provide(Reports.class, writer);
		new ReportCommands(ctx, writer).register();
	}
}
