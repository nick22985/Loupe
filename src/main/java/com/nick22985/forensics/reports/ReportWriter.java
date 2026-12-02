package com.nick22985.forensics.reports;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.OreIndex;
import com.nick22985.forensics.api.Report;
import com.nick22985.forensics.api.Reports;
import com.nick22985.forensics.api.ServerClock;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.util.CsvUtil;
import com.nick22985.forensics.api.util.ReportUtil;
import com.nick22985.forensics.api.util.SessionFileUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.ScreenshotResult;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ReportWriter implements Reports {
	private static final String REPORTS = "reports";
	private static final int DELAY_TICKS = 3;
	private static final String CAPTURE = "forensics-report.png";
	private final ModuleContext ctx;

	public ReportWriter(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public Path folder(String server, String name) {
		return this.ctx.dataDir().resolve(REPORTS).resolve(SessionFileUtil.folderName(server)).resolve(name);
	}

	public Report report(String name) {
		Sessions sessions = this.ctx.services().get(Sessions.class);
		Session session = sessions.active();
		if (session == null) {
			return null;
		}
		List<Edit> edits = session.visible();
		return new Report(name, session.key().server(), session.key().dimension(), this.ctx.services().get(ServerClock.class).zone(), Instant.now(),
			edits, this.ctx.services().get(OreIndex.class).deposits(session), session.annotations().list(), null);
	}

	public Path write(Report report) throws IOException {
		Path folder = this.folder(report.server(), report.name());
		Files.createDirectories(folder);
		Files.writeString(folder.resolve(ReportUtil.MARKDOWN), ReportUtil.markdown(report), StandardCharsets.UTF_8);
		try (Writer out = Files.newBufferedWriter(folder.resolve(ReportUtil.CSV), StandardCharsets.UTF_8)) {
			CsvUtil.write(out, report.edits());
		}
		return folder;
	}

	@Override
	public Path create(String name, boolean screenshot) throws IOException {
		Report report = this.report(name);
		if (report == null || report.edits().isEmpty()) {
			return null;
		}
		Path folder = this.write(report);
		if (screenshot) {
			this.ctx.platform().scheduler().later(DELAY_TICKS, () -> this.ctx.client().screenshots().capture(CAPTURE, result -> this.captured(report, result)));
		}
		return folder;
	}

	private void captured(Report report, ScreenshotResult result) {
		String error = result.error();
		if (result.ok()) {
			try {
				Path folder = this.folder(report.server(), report.name());
				Files.move(result.path(), folder.resolve(ReportUtil.SCREENSHOT), StandardCopyOption.REPLACE_EXISTING);
				this.write(report.withScreenshot(ReportUtil.SCREENSHOT));
				return;
			} catch (IOException e) {
				error = e.getMessage();
			}
		}
		this.ctx.client().chat().message(this.ctx.tr("screenshot_failed", error).withStyle(Style.EMPTY.withColor(Formatting.RED)));
	}
}
