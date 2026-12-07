package com.nick22985.packtools;

import com.nick22985.lib.platform.AtlasInfo;
import com.nick22985.lib.platform.ReloadReport;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record ReloadRecord(ReloadReport report, List<PackSummary> packs, boolean scanned) {
	public ReloadRecord withPacks(List<PackSummary> packs) {
		return new ReloadRecord(this.report, List.copyOf(packs), true);
	}

	public long atlasBytes() {
		long total = 0;
		for (AtlasInfo atlas : this.report.atlases()) {
			total += atlas.bytes();
		}
		return total;
	}

	public int mipWarnings() {
		int total = 0;
		for (AtlasInfo atlas : this.report.atlases()) {
			if (atlas.mipDropped()) {
				total++;
			}
		}
		return total;
	}
}
