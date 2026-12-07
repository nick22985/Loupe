package com.nick22985.packtools;

import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record PackSummary(String id, String title, String source, String error, int files, long bytes, int textures, long pixels, int models, int items, int blockstates,
	int sounds, long soundBytes, List<FontEntry> fonts, List<TextureEntry> biggest, List<PackIssue> issues, List<PackIssueTotal> totals) {
	public long textureBytes() {
		return this.pixels * 4L;
	}

	public int glyphs() {
		int total = 0;
		for (FontEntry font : this.fonts) {
			total += font.glyphs();
		}
		return total;
	}

	public List<PackIssue> issues(String kind) {
		List<PackIssue> out = new ArrayList<>();
		for (PackIssue issue : this.issues) {
			if (issue.kind().equals(kind)) {
				out.add(issue);
			}
		}
		return out;
	}

	public PackIssueTotal total(String kind) {
		for (PackIssueTotal total : this.totals) {
			if (total.kind().equals(kind)) {
				return total;
			}
		}
		return null;
	}
}
