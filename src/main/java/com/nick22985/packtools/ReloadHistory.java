package com.nick22985.packtools;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.PackContents;
import com.nick22985.lib.platform.ReloadReport;
import com.nick22985.packtools.util.PackFormatUtil;
import com.nick22985.packtools.util.PackHistoryUtil;
import com.nick22985.packtools.util.PackSummaryUtil;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class ReloadHistory {
	private static final int LIMIT = 30;

	private final ModuleContext ctx;
	private final Path file;
	private final List<ReloadRecord> records = new ArrayList<>();
	private long version;
	private int scanning;

	public ReloadHistory(ModuleContext ctx) {
		this.ctx = ctx;
		this.file = ctx.dataDir().resolve("history.json");
	}

	public Path root() {
		return this.file.getParent();
	}

	public void start() {
		this.load();
		ReloadReport newest = null;
		for (ReloadReport report : this.ctx.client().packs().reloads()) {
			this.add(report, false);
			if (newest == null || report.started() > newest.started()) {
				newest = report;
			}
		}
		if (newest != null && !this.ctx.client().packs().reloading()) {
			this.scan(newest.started());
		}
		this.ctx.client().packs().watch(report -> this.add(report, true));
	}

	public synchronized List<ReloadRecord> records() {
		return List.copyOf(this.records);
	}

	public synchronized long version() {
		return this.version;
	}

	public synchronized boolean scanning() {
		return this.scanning > 0;
	}

	private void add(ReloadReport report, boolean scan) {
		synchronized (this) {
			for (ReloadRecord record : this.records) {
				if (record.report().started() == report.started()) {
					return;
				}
			}
			this.records.add(new ReloadRecord(report, List.of(), false));
			this.records.sort(Comparator.comparingLong((ReloadRecord record) -> record.report().started()).reversed());
			while (this.records.size() > LIMIT) {
				this.records.remove(this.records.size() - 1);
			}
			this.version++;
			this.save();
		}
		if (scan) {
			this.scan(report.started());
		}
	}

	private void scan(long started) {
		synchronized (this) {
			this.scanning++;
			this.version++;
		}
		this.ctx.client().packs().scan().thenApply(this::summarize).whenComplete((packs, error) -> {
			synchronized (this) {
				this.scanning--;
				this.version++;
				if (error != null) {
					this.ctx.log().warn("Couldn't scan the resource packs: " + error.getMessage());
					return;
				}
				for (int i = 0; i < this.records.size(); i++) {
					if (this.records.get(i).report().started() == started) {
						this.records.set(i, this.records.get(i).withPacks(packs));
					}
				}
				this.save();
			}
		});
	}

	private List<PackSummary> summarize(List<PackContents> packs) {
		List<PackSummary> out = new ArrayList<>();
		for (PackContents pack : packs) {
			out.add(PackSummaryUtil.summarize(pack));
		}
		return out;
	}

	private void load() {
		if (!Files.isRegularFile(this.file)) {
			return;
		}
		try {
			List<ReloadRecord> loaded = PackHistoryUtil.read(Files.readString(this.file, StandardCharsets.UTF_8));
			synchronized (this) {
				this.records.addAll(loaded.subList(0, Math.min(LIMIT, loaded.size())));
				this.version++;
			}
		} catch (IOException | JsonException e) {
			this.ctx.log().warn("Couldn't read " + this.file + ": " + e.getMessage());
		}
	}

	private void save() {
		try {
			Files.createDirectories(this.file.getParent());
			Files.writeString(this.file, PackHistoryUtil.write(this.records), StandardCharsets.UTF_8);
		} catch (IOException e) {
			this.ctx.log().warn("Couldn't save " + this.file + ": " + e.getMessage());
		}
	}

	public Path export(String text, long started, String extension) throws IOException {
		Path path = this.root().resolve("reload_" + PackFormatUtil.fileTime(started) + "." + extension);
		Files.createDirectories(path.getParent());
		Files.writeString(path, text, StandardCharsets.UTF_8);
		return path;
	}
}
