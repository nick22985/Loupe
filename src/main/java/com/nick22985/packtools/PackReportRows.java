package com.nick22985.packtools;

import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.AtlasInfo;
import com.nick22985.lib.platform.ReloadDiagnostics;
import com.nick22985.lib.platform.ReloadFreeze;
import com.nick22985.lib.platform.ReloadHotspot;
import com.nick22985.lib.platform.ReloadMessage;
import com.nick22985.lib.platform.ReloadPause;
import com.nick22985.lib.platform.ReloadReport;
import com.nick22985.lib.platform.ReloadStage;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Theme;
import com.nick22985.packtools.util.PackFormatUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongFunction;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PackReportRows {
	public static final int SUMMARY = 0;
	public static final int PROBLEMS = 1;
	public static final int STAGES = 2;
	public static final int ATLASES = 3;
	public static final int PACKS = 4;
	private static final long STAGE_MIN_NANOS = 1_000_000L;
	private static final double NOISE = 0.05;
	private static final double HEAP_WARN = 0.8;
	private static final double GC_WARN = 0.25;
	private static final int ATLAS_WARN = 8192;
	private static final int ATLAS_LIMIT = 16384;
	private static final int PAUSE_ROWS = 20;
	private static final int STACK_ROWS = 6;

	private final ModuleContext ctx;

	public PackReportRows(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public List<ReportRow> rows(int view, ReloadRecord record, ReloadRecord previous, boolean scanning) {
		return switch (view) {
			case PROBLEMS -> this.problems(record, scanning);
			case STAGES -> this.stages(record, previous);
			case ATLASES -> this.atlases(record, previous);
			case PACKS -> this.packs(record, previous, scanning);
			default -> this.summary(record, previous);
		};
	}

	public List<ReportRow> all(ReloadRecord record, ReloadRecord previous) {
		List<ReportRow> rows = new ArrayList<>();
		rows.addAll(this.summary(record, previous));
		rows.add(ReportRow.heading(this.ctx.tr("view.problems")));
		rows.addAll(this.problems(record, false));
		rows.add(ReportRow.heading(this.ctx.tr("view.stages")));
		rows.addAll(this.stages(record, previous));
		rows.add(ReportRow.heading(this.ctx.tr("view.atlases")));
		rows.addAll(this.atlases(record, previous));
		rows.add(ReportRow.heading(this.ctx.tr("view.packs")));
		rows.addAll(this.packs(record, previous, false));
		return rows;
	}

	private List<ReportRow> summary(ReloadRecord record, ReloadRecord previous) {
		ReloadReport report = record.report();
		ReloadReport before = previous == null ? null : previous.report();
		List<ReportRow> rows = new ArrayList<>();
		rows.add(ReportRow.heading(this.ctx.tr(report.failed() ? "summary.heading.failed" : "summary.heading", PackFormatUtil.date(report.started()))));
		if (report.place() != null) {
			rows.add(ReportRow.of(0, this.ctx.tr("summary.place"), Theme.LABEL, Text.literal(report.place()), Text.EMPTY, Text.EMPTY, Theme.LABEL));
		}
		rows.add(ReportRow.of(0, this.ctx.tr("summary.loaded"), Theme.LABEL, this.packKinds(report), Text.EMPTY, Text.EMPTY, Theme.LABEL));
		rows.add(this.metric(0, "summary.total", Text.EMPTY, report.nanos(), before == null ? null : before.nanos(), PackFormatUtil::duration, PackFormatUtil::signedDuration));
		rows.add(this.metric(0, "summary.longest", this.counted("summary.frames", report.frames()), report.longestFrameNanos(), before == null ? null : before.longestFrameNanos(),
			PackFormatUtil::duration, PackFormatUtil::signedDuration));
		rows.add(this.metric(0, "summary.stalls", this.counted("summary.stalls.detail", report.stalls()), report.stallNanos(), before == null ? null : before.stallNanos(),
			PackFormatUtil::duration, PackFormatUtil::signedDuration));
		rows.add(this.metric(0, "summary.gc", this.counted("summary.gc.detail", report.gcCount()), report.gcMillis() * 1_000_000L, before == null ? null : before.gcMillis() * 1_000_000L,
			PackFormatUtil::duration, PackFormatUtil::signedDuration));
		rows.add(this.metric(0, "summary.heap.peak", this.ctx.tr("summary.heap.max", PackFormatUtil.bytes(report.heapMax())), report.heapPeak(), before == null ? null : before.heapPeak(),
			PackFormatUtil::bytes, PackFormatUtil::signedBytes));
		rows.add(this.metric(0, "summary.heap.before", Text.EMPTY, report.heapBefore(), null, PackFormatUtil::bytes, PackFormatUtil::signedBytes));
		rows.add(this.metric(0, "summary.heap.after", Text.EMPTY, report.heapAfter(), before == null ? null : before.heapAfter(), PackFormatUtil::bytes, PackFormatUtil::signedBytes));
		rows.add(this.metric(0, "summary.atlases", this.counted("summary.atlases.detail", report.atlases().size()), record.atlasBytes(), previous == null ? null : previous.atlasBytes(),
			PackFormatUtil::bytes, PackFormatUtil::signedBytes));
		if (record.mipWarnings() > 0) {
			rows.add(ReportRow.of(0, this.counted("summary.mip", record.mipWarnings()), Theme.GOLD, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
		}
		if (!report.stages().isEmpty()) {
			ReloadStage slowest = report.stages().get(0);
			rows.add(ReportRow.of(0, this.ctx.tr("summary.slowest"), Theme.LABEL, Text.literal(PackFormatUtil.stage(slowest.name())), Text.literal(PackFormatUtil.duration(slowest.nanos())), Text.EMPTY, Theme.LABEL));
		}
		rows.add(ReportRow.heading(this.ctx.tr("summary.packs", report.packs().size())));
		for (String pack : report.packs()) {
			boolean added = before != null && !before.packs().contains(pack);
			rows.add(ReportRow.of(1, Text.literal(pack), Theme.TEXT, this.packKind(pack), Text.EMPTY, added ? this.ctx.tr("change.added") : Text.EMPTY, Theme.AQUA));
		}
		if (before != null) {
			for (String pack : before.packs()) {
				if (!report.packs().contains(pack)) {
					rows.add(ReportRow.of(1, Text.literal(pack), Theme.FAINT, this.packKind(pack), Text.EMPTY, this.ctx.tr("change.removed"), Theme.FAINT));
				}
			}
		}
		if (previous == null) {
			rows.add(ReportRow.of(0, this.ctx.tr("summary.first"), Theme.FAINT, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
		}
		return rows;
	}

	private List<ReportRow> problems(ReloadRecord record, boolean scanning) {
		ReloadReport report = record.report();
		ReloadDiagnostics diagnostics = report.diagnostics();
		List<ReportRow> rows = new ArrayList<>();
		if (report.failed()) {
			this.finding(rows, Theme.RED, this.ctx.tr("problem.failed"), "problem.failed.tip");
		}
		if (report.heapMax() > 0 && report.heapPeak() >= report.heapMax() * HEAP_WARN) {
			this.finding(rows, Theme.RED, this.ctx.tr("problem.heap", PackFormatUtil.percent(report.heapPeak(), report.heapMax())), "problem.heap.tip");
		}
		if (report.stalls() > 0) {
			this.finding(rows, Theme.GOLD, this.counted("problem.frozen", report.stalls(), PackFormatUtil.duration(report.stallNanos())), "problem.frozen.tip");
		}
		if (report.nanos() > 0 && report.gcMillis() * 1_000_000L >= report.nanos() * GC_WARN) {
			this.finding(rows, Theme.GOLD, this.ctx.tr("problem.gc", PackFormatUtil.percent(report.gcMillis() * 1_000_000L, report.nanos())), "problem.gc.tip");
		}
		if (record.mipWarnings() > 0) {
			this.finding(rows, Theme.GOLD, this.counted("problem.mip", record.mipWarnings()), "problem.mip.tip");
		}
		for (AtlasInfo atlas : report.atlases()) {
			if (Math.max(atlas.width(), atlas.height()) >= ATLAS_WARN) {
				this.finding(rows, Math.max(atlas.width(), atlas.height()) >= ATLAS_LIMIT ? Theme.RED : Theme.GOLD,
					this.ctx.tr("problem.atlas", PackFormatUtil.atlas(atlas.id()), PackFormatUtil.size(atlas.width(), atlas.height())), "problem.atlas.tip");
			}
		}
		int logged = diagnostics.messageCount();
		if (logged > 0) {
			boolean errors = false;
			for (ReloadMessage message : diagnostics.messages()) {
				errors |= message.error();
			}
			this.finding(rows, errors ? Theme.RED : Theme.GOLD, this.counted("problem.log", logged), "problem.log.tip");
		}
		if (record.scanned()) {
			for (PackSummary pack : record.packs()) {
				this.packIssues(rows, pack);
			}
		} else if (scanning) {
			rows.add(ReportRow.of(0, this.ctx.tr("pack.scanning"), Theme.FAINT, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
		}
		if (rows.isEmpty()) {
			rows.add(ReportRow.of(0, this.ctx.tr("problem.none"), Theme.GREEN, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
		}
		this.freezes(rows, report);
		this.hotspots(rows, report);
		this.pauses(rows, diagnostics);
		this.messages(rows, diagnostics);
		return rows;
	}

	private void finding(List<ReportRow> rows, int color, Text label, String tip) {
		rows.add(ReportRow.of(0, label, color, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
		rows.add(ReportRow.of(1, this.ctx.tr(tip), Theme.FAINT, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
	}

	private void packIssues(List<ReportRow> rows, PackSummary pack) {
		for (PackIssueTotal total : pack.totals()) {
			String key = "issue." + total.kind();
			int color = switch (total.kind()) {
				case PackIssue.ATLAS -> Theme.LABEL;
				case PackIssue.BROKEN, PackIssue.MISSING, PackIssue.INVALID_PATH -> Theme.RED;
				default -> Theme.GOLD;
			};
			this.finding(rows, color, this.ctx.tr("issue.pack", pack.title(), this.counted(key, total.count(), PackFormatUtil.bytes(total.bytes()))), key + ".tip");
			List<PackIssue> issues = pack.issues(total.kind());
			for (PackIssue issue : issues) {
				this.issue(rows, issue);
			}
			if (total.count() > issues.size()) {
				rows.add(ReportRow.of(2, this.ctx.tr("atlas.more", total.count() - issues.size()), Theme.FAINT, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
			}
		}
	}

	private void issue(List<ReportRow> rows, PackIssue issue) {
		String path = issue.paths().get(0);
		String size = PackFormatUtil.size(issue.width(), issue.height());
		Text bytes = issue.kind().equals(PackIssue.MISSING) ? Text.EMPTY : Text.literal(PackFormatUtil.bytes(issue.bytes()));
		Text detail = switch (issue.kind()) {
			case PackIssue.LARGE -> Text.literal(size);
			case PackIssue.ANIMATED -> this.counted("issue.frames", issue.amount(), size);
			case PackIssue.DUPLICATE, PackIssue.DUPLICATE_CONFIG -> this.counted("issue.copies", issue.amount());
			case PackIssue.BLOATED -> this.ctx.tr("issue.decoded", size, PackFormatUtil.bytes(issue.amount()));
			case PackIssue.UNSTREAMED -> this.ctx.tr("issue.event", issue.paths().size() > 1 ? issue.paths().get(1) : "");
			case PackIssue.ATLAS -> this.counted("issue.folder", issue.amount(), issue.paths().size() > 1 ? issue.paths().get(1) : "");
			case PackIssue.BROKEN -> this.broken(issue.paths().size() > 1 ? issue.paths().get(1) : "");
			case PackIssue.MISSING -> this.counted("issue.referrers", issue.amount(), issue.paths().size() > 1 ? issue.paths().get(1) : "");
			case PackIssue.HIDDEN -> this.ctx.tr("issue.hidden_by", issue.paths().size() > 1 ? issue.paths().get(1) : "");
			case PackIssue.UNUSED -> Text.literal(size);
			case PackIssue.STEREO -> this.ctx.tr("issue.channels", issue.amount());
			default -> Text.EMPTY;
		};
		rows.add(ReportRow.of(2, Text.literal(path), Theme.TEXT, detail, bytes, Text.EMPTY, Theme.LABEL));
		if (issue.kind().equals(PackIssue.DUPLICATE) || issue.kind().equals(PackIssue.DUPLICATE_CONFIG)) {
			for (String copy : issue.paths().subList(1, issue.paths().size())) {
				rows.add(ReportRow.of(3, Text.literal(copy), Theme.FAINT, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
			}
		}
	}

	private Text broken(String error) {
		String[] parts = error.split(":", 3);
		if (parts.length < 3) {
			return Text.literal(error);
		}
		return this.ctx.tr("issue.broken.at", parts[0], parts[1], parts[2]);
	}

	private void freezes(List<ReportRow> rows, ReloadReport report) {
		List<ReloadFreeze> freezes = report.diagnostics().freezes();
		if (freezes.isEmpty()) {
			return;
		}
		rows.add(ReportRow.heading(this.ctx.tr("problem.freezes", freezes.size())));
		for (ReloadFreeze freeze : freezes) {
			long start = freeze.offsetMillis();
			long end = start + freeze.nanos() / 1_000_000L;
			long gc = 0;
			for (ReloadPause pause : report.diagnostics().pauses()) {
				gc += Math.max(0, Math.min(end, pause.offsetMillis() + pause.millis()) - Math.max(start, pause.offsetMillis()));
			}
			gc = Math.min(gc, freeze.nanos() / 1_000_000L);
			Text detail = gc > 0 ? this.ctx.tr("problem.freeze.gc", PackFormatUtil.duration(gc * 1_000_000L)) : Text.EMPTY;
			rows.add(ReportRow.of(0, this.ctx.tr("problem.at", PackFormatUtil.duration(start * 1_000_000L)), Theme.LABEL, detail, Text.literal(PackFormatUtil.duration(freeze.nanos())),
				Text.EMPTY, Theme.LABEL));
		}
	}

	private void hotspots(List<ReportRow> rows, ReloadReport report) {
		ReloadDiagnostics diagnostics = report.diagnostics();
		if (diagnostics.sampleMillis() <= 0 || report.stalls() == 0 && diagnostics.hotspots().isEmpty()) {
			return;
		}
		rows.add(ReportRow.heading(this.ctx.tr("problem.hotspots")));
		rows.add(ReportRow.of(0, this.ctx.tr("problem.hotspots.tip", diagnostics.sampleMillis()), Theme.FAINT, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
		if (diagnostics.hotspots().isEmpty()) {
			rows.add(ReportRow.of(0, this.ctx.tr("problem.hotspots.none"), Theme.FAINT, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
			return;
		}
		int total = diagnostics.hotspotSamples();
		for (ReloadHotspot hotspot : diagnostics.hotspots()) {
			int first = PackFormatUtil.ownFrame(hotspot.frames());
			List<String> rest = hotspot.frames().subList(first + 1, Math.min(hotspot.frames().size(), first + 1 + STACK_ROWS));
			Text detail = rest.isEmpty() ? Text.EMPTY : Text.literal("< " + String.join(" < ", rest));
			rows.add(ReportRow.of(0, Text.literal(hotspot.frames().get(first)), Theme.TEXT, detail,
				Text.literal(PackFormatUtil.duration((long) hotspot.samples() * diagnostics.sampleMillis() * 1_000_000L)),
				Text.literal(PackFormatUtil.percent(hotspot.samples(), total)), Theme.FAINT));
		}
	}

	private void pauses(List<ReportRow> rows, ReloadDiagnostics diagnostics) {
		if (diagnostics.pauses().isEmpty()) {
			return;
		}
		rows.add(ReportRow.heading(this.ctx.tr("problem.pauses", diagnostics.pauses().size())));
		List<ReloadPause> pauses = new ArrayList<>(diagnostics.pauses());
		pauses.sort(Comparator.comparingLong(ReloadPause::millis).reversed());
		for (ReloadPause pause : pauses.subList(0, Math.min(PAUSE_ROWS, pauses.size()))) {
			rows.add(ReportRow.of(0, this.ctx.tr("problem.at", PackFormatUtil.duration(pause.offsetMillis() * 1_000_000L)), Theme.LABEL,
				Text.literal(pause.collector() + ", " + pause.cause()), Text.literal(PackFormatUtil.duration(pause.millis() * 1_000_000L)), Text.EMPTY, Theme.LABEL));
		}
		if (pauses.size() > PAUSE_ROWS) {
			rows.add(ReportRow.of(0, this.ctx.tr("atlas.more", pauses.size() - PAUSE_ROWS), Theme.FAINT, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
		}
	}

	private void messages(List<ReportRow> rows, ReloadDiagnostics diagnostics) {
		if (diagnostics.messages().isEmpty()) {
			return;
		}
		rows.add(ReportRow.heading(this.ctx.tr("problem.messages", diagnostics.messageCount())));
		for (ReloadMessage message : diagnostics.messages()) {
			Text count = message.count() > 1 ? Text.literal("×" + message.count()) : Text.EMPTY;
			rows.add(ReportRow.of(0, Text.literal(PackFormatUtil.line(message.text())), message.error() ? Theme.RED : Theme.GOLD, Text.literal(PackFormatUtil.logger(message.logger())),
				count, Text.EMPTY, Theme.LABEL));
		}
	}

	private List<ReportRow> stages(ReloadRecord record, ReloadRecord previous) {
		List<ReportRow> rows = new ArrayList<>();
		Map<String, Long> before = new HashMap<>();
		if (previous != null) {
			for (ReloadStage stage : previous.report().stages()) {
				before.merge(stage.name(), stage.nanos(), Long::sum);
			}
		}
		int hidden = 0;
		for (ReloadStage stage : record.report().stages()) {
			if (stage.nanos() < STAGE_MIN_NANOS) {
				hidden++;
				continue;
			}
			Text detail = this.ctx.tr("stage.split", PackFormatUtil.duration(stage.prepareNanos()), PackFormatUtil.duration(stage.applyNanos()));
			rows.add(this.metric(0, Text.literal(PackFormatUtil.stage(stage.name())), detail, stage.nanos(), previous == null ? null : before.getOrDefault(stage.name(), 0L), PackFormatUtil::duration,
				PackFormatUtil::signedDuration));
		}
		if (hidden > 0) {
			rows.add(ReportRow.of(0, this.counted("stage.hidden", hidden), Theme.FAINT, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
		}
		if (record.report().stages().isEmpty()) {
			rows.add(ReportRow.of(0, this.ctx.tr("stage.none"), Theme.FAINT, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
		}
		return rows;
	}

	private List<ReportRow> atlases(ReloadRecord record, ReloadRecord previous) {
		List<ReportRow> rows = new ArrayList<>();
		Map<String, AtlasInfo> before = new HashMap<>();
		if (previous != null) {
			for (AtlasInfo atlas : previous.report().atlases()) {
				before.put(atlas.id(), atlas);
			}
		}
		for (AtlasInfo atlas : record.report().atlases()) {
			AtlasInfo old = before.get(atlas.id());
			Text detail = this.ctx.tr("atlas.detail", PackFormatUtil.size(atlas.width(), atlas.height()), atlas.mipLevel(), this.counted("atlas.sprites", atlas.sprites()));
			Long oldBytes = previous == null ? null : old == null ? 0L : old.bytes();
			rows.add(this.metric(0, Text.literal(PackFormatUtil.atlas(atlas.id())), detail, atlas.bytes(), oldBytes, PackFormatUtil::bytes, PackFormatUtil::signedBytes));
			if (old != null && (old.width() != atlas.width() || old.height() != atlas.height())) {
				rows.add(ReportRow.of(1, this.ctx.tr("atlas.resized", PackFormatUtil.size(old.width(), old.height()), PackFormatUtil.size(atlas.width(), atlas.height())), Theme.LABEL,
					Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
			}
			if (atlas.mipDropped()) {
				rows.add(ReportRow.of(1, this.counted("atlas.mip", atlas.limitingCount(), atlas.requestedMip(), atlas.mipLevel()), Theme.GOLD, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
				for (String sprite : atlas.limiting()) {
					rows.add(ReportRow.of(2, Text.literal(sprite), Theme.TEXT, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
				}
				if (atlas.limitingCount() > atlas.limiting().size()) {
					rows.add(ReportRow.of(2, this.ctx.tr("atlas.more", atlas.limitingCount() - atlas.limiting().size()), Theme.FAINT, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
				}
			}
		}
		if (record.report().atlases().isEmpty()) {
			rows.add(ReportRow.of(0, this.ctx.tr("atlas.none"), Theme.FAINT, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
		}
		return rows;
	}

	private List<ReportRow> packs(ReloadRecord record, ReloadRecord previous, boolean scanning) {
		List<ReportRow> rows = new ArrayList<>();
		if (!record.scanned()) {
			rows.add(ReportRow.of(0, this.ctx.tr(scanning ? "pack.scanning" : "pack.unscanned"), Theme.FAINT, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
			return rows;
		}
		if (record.packs().isEmpty()) {
			rows.add(ReportRow.of(0, this.ctx.tr("pack.none"), Theme.FAINT, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
			return rows;
		}
		Map<String, PackSummary> before = new HashMap<>();
		if (previous != null && previous.scanned()) {
			for (PackSummary pack : previous.packs()) {
				before.put(pack.id(), pack);
			}
		}
		for (PackSummary pack : record.packs()) {
			PackSummary old = before.get(pack.id());
			rows.add(ReportRow.heading(this.ctx.tr("pack.heading", pack.title(), this.ctx.tr("source." + pack.source()))));
			if (pack.error() != null) {
				rows.add(ReportRow.of(1, this.ctx.tr("pack.error", pack.error()), Theme.RED, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
			}
			rows.add(this.metric(1, "pack.files", this.counted("count", pack.files()), pack.bytes(), old == null ? null : old.bytes(), PackFormatUtil::bytes, PackFormatUtil::signedBytes));
			rows.add(this.metric(1, "pack.textures", this.counted("pack.textures.detail", pack.textures(), PackFormatUtil.pixels(pack.pixels())), pack.textureBytes(),
				old == null ? null : old.textureBytes(), PackFormatUtil::bytes, PackFormatUtil::signedBytes));
			rows.add(this.count(1, "pack.models", pack.models(), old == null ? null : old.models()));
			rows.add(this.count(1, "pack.items", pack.items(), old == null ? null : old.items()));
			rows.add(this.count(1, "pack.blockstates", pack.blockstates(), old == null ? null : old.blockstates()));
			rows.add(this.metric(1, "pack.sounds", this.counted("count", pack.sounds()), pack.soundBytes(), old == null ? null : old.soundBytes(), PackFormatUtil::bytes,
				PackFormatUtil::signedBytes));
			rows.add(this.count(1, "pack.fonts", pack.glyphs(), old == null ? null : old.glyphs()));
			for (FontEntry font : pack.fonts()) {
				rows.add(ReportRow.of(2, Text.literal(font.path()), Theme.TEXT, this.counted("pack.font.detail", font.providers(), String.join(", ", font.types())),
					this.counted("pack.glyphs", font.glyphs()), Text.EMPTY, Theme.LABEL));
			}
			if (!pack.biggest().isEmpty()) {
				rows.add(ReportRow.of(1, this.ctx.tr("pack.biggest"), Theme.LABEL, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL));
				for (TextureEntry texture : pack.biggest()) {
					rows.add(ReportRow.of(2, Text.literal(texture.path()), Theme.TEXT, Text.literal(PackFormatUtil.size(texture.width(), texture.height())),
						Text.literal(PackFormatUtil.bytes(texture.pixels() * 4L)), Text.literal(PackFormatUtil.bytes(texture.size())), Theme.FAINT));
				}
			}
		}
		return rows;
	}

	public Text origin(ReloadReport report) {
		Text packs = this.packKinds(report);
		return report.place() == null ? packs : this.ctx.tr("origin.at", report.place(), packs);
	}

	private Text packKinds(ReloadReport report) {
		List<String> servers = new ArrayList<>();
		boolean world = false;
		List<String> local = new ArrayList<>();
		for (String pack : report.packs()) {
			String name = PackFormatUtil.localPack(pack);
			if (PackFormatUtil.serverPack(pack)) {
				servers.add(PackFormatUtil.serverTag(pack));
			} else if (PackFormatUtil.worldPack(pack)) {
				world = true;
			} else if (name != null) {
				local.add(name);
			}
		}
		List<Text> parts = new ArrayList<>();
		if (!servers.isEmpty()) {
			parts.add(this.counted("origin.server", servers.size(), servers.get(0)));
		}
		if (world) {
			parts.add(this.ctx.tr("origin.world"));
		}
		for (String name : local) {
			parts.add(Text.literal(name));
		}
		if (parts.isEmpty()) {
			return this.ctx.tr("origin.none");
		}
		List<Text> joined = new ArrayList<>();
		for (Text part : parts) {
			if (!joined.isEmpty()) {
				joined.add(Text.literal(", "));
			}
			joined.add(part);
		}
		return Text.join(joined);
	}

	private Text packKind(String pack) {
		if (PackFormatUtil.serverPack(pack)) {
			return this.ctx.tr("kind.server");
		}
		if (PackFormatUtil.worldPack(pack)) {
			return this.ctx.tr("kind.world");
		}
		return PackFormatUtil.localPack(pack) != null ? this.ctx.tr("kind.local") : this.ctx.tr("kind.builtin");
	}

	public Text counted(String key, long count, Object... args) {
		if (count == 1) {
			return this.ctx.tr(key + ".one", args);
		}
		Object[] all = new Object[args.length + 1];
		all[0] = count;
		System.arraycopy(args, 0, all, 1, args.length);
		return this.ctx.tr(key, all);
	}

	private ReportRow count(int indent, String key, int value, Integer before) {
		Text change = Text.EMPTY;
		if (before != null && before != value) {
			change = Text.literal(PackFormatUtil.signed(value - before));
		}
		return ReportRow.of(indent, this.ctx.tr(key), Theme.LABEL, Text.EMPTY, Text.literal(String.valueOf(value)), change, Theme.LABEL);
	}

	private ReportRow metric(int indent, String key, Text detail, long value, Long before, LongFunction<String> format, LongFunction<String> signed) {
		return this.metric(indent, this.ctx.tr(key), detail, value, before, format, signed);
	}

	private ReportRow metric(int indent, Text label, Text detail, long value, Long before, LongFunction<String> format, LongFunction<String> signed) {
		Text change = Text.EMPTY;
		int color = Theme.FAINT;
		if (before != null) {
			long delta = value - before;
			change = Text.literal(signed.apply(delta));
			if (Math.abs(delta) > Math.max(1L, Math.abs(before)) * NOISE) {
				color = delta > 0 ? Theme.RED : Theme.GREEN;
			}
		}
		return ReportRow.of(indent, label, Theme.LABEL, detail, Text.literal(format.apply(value)), change, color);
	}
}
