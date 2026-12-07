package com.nick22985.packtools;

import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.GameInfo;
import com.nick22985.lib.platform.ReloadReport;
import com.nick22985.lib.ui.UiHost;
import com.nick22985.lib.util.TextResolveUtil;
import com.nick22985.packtools.util.PackFormatUtil;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PackAgentReport {
	private static final int GLOSSARY_LINES = 11;

	private final ModuleContext ctx;
	private final PackReportRows builder;

	public PackAgentReport(ModuleContext ctx, PackReportRows builder) {
		this.ctx = ctx;
		this.builder = builder;
	}

	public String build(List<ReloadRecord> records, int selected) {
		StringBuilder out = new StringBuilder();
		out.append("# ").append(this.text("agent.title")).append("\n\n");
		out.append(this.text("agent.intro")).append("\n\n");
		this.environment(out, records.get(selected).report());
		this.glossary(out);
		this.history(out, records);
		out.append("## ").append(this.text("agent.selected")).append("\n\n");
		ReloadRecord previous = selected + 1 < records.size() ? records.get(selected + 1) : null;
		boolean blank = true;
		for (ReportRow row : this.builder.all(records.get(selected), previous)) {
			if (row.heading() && !blank) {
				out.append('\n');
			}
			out.append(row.markdown(this.host())).append('\n');
			if (row.heading()) {
				out.append('\n');
			}
			blank = row.heading();
		}
		return out.toString();
	}

	private void environment(StringBuilder out, ReloadReport report) {
		GameInfo game = this.ctx.platform().game();
		out.append("## ").append(this.text("agent.environment")).append("\n\n");
		this.item(out, "agent.env.minecraft", game.versionName());
		this.item(out, "agent.env.loupe", game.modVersion());
		this.item(out, "agent.env.java", System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")");
		this.item(out, "agent.env.os", System.getProperty("os.name") + " " + System.getProperty("os.version") + " " + System.getProperty("os.arch"));
		this.item(out, "agent.env.cpu", String.valueOf(Runtime.getRuntime().availableProcessors()));
		this.item(out, "agent.env.heap", PackFormatUtil.bytes(report.heapMax()));
		List<String> collectors = new ArrayList<>();
		for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
			collectors.add(bean.getName());
		}
		this.item(out, "agent.env.gc", String.join(", ", collectors));
		List<String> flags = PackFormatUtil.jvmFlags(ManagementFactory.getRuntimeMXBean().getInputArguments());
		if (!flags.isEmpty()) {
			this.item(out, "agent.env.flags", "`" + String.join(" ", flags) + "`");
		}
		out.append('\n');
	}

	private void glossary(StringBuilder out) {
		out.append("## ").append(this.text("agent.glossary")).append("\n\n");
		for (int i = 1; i <= GLOSSARY_LINES; i++) {
			out.append("- ").append(this.text("agent.glossary." + i)).append('\n');
		}
		out.append('\n');
	}

	private void history(StringBuilder out, List<ReloadRecord> records) {
		out.append("## ").append(this.text("agent.history")).append("\n\n");
		List<String> columns = List.of("agent.column.when", "agent.column.loaded", "column.total", "column.change", "column.frame", "agent.column.frozen", "column.heap", "column.atlases", "agent.column.packs");
		StringBuilder rule = new StringBuilder("|");
		out.append('|');
		for (String column : columns) {
			out.append(' ').append(this.text(column)).append(" |");
			rule.append(" --- |");
		}
		out.append('\n').append(rule).append('\n');
		for (int i = 0; i < records.size(); i++) {
			ReloadRecord record = records.get(i);
			ReloadReport report = record.report();
			String change = i + 1 < records.size() ? PackFormatUtil.signedDuration(report.nanos() - records.get(i + 1).report().nanos()) : "";
			String total = PackFormatUtil.duration(report.nanos()) + (report.failed() ? " " + this.text("agent.failed") : "");
			List<String> cells = List.of(PackFormatUtil.date(report.started()), TextResolveUtil.resolve(this.builder.origin(report), this.host()), total, change, PackFormatUtil.duration(report.longestFrameNanos()),
				PackFormatUtil.duration(report.stallNanos()), PackFormatUtil.bytes(report.heapPeak()), PackFormatUtil.bytes(record.atlasBytes()), String.valueOf(report.packs().size()));
			out.append('|');
			for (String cell : cells) {
				out.append(' ').append(PackFormatUtil.cell(cell)).append(" |");
			}
			out.append('\n');
		}
		out.append('\n');
	}

	private void item(StringBuilder out, String key, String value) {
		out.append("- ").append(this.text(key)).append(": ").append(value).append('\n');
	}

	private String text(String key) {
		return TextResolveUtil.resolve(this.ctx.tr(key), this.host());
	}

	private UiHost host() {
		return this.ctx.client().screens().host();
	}
}
