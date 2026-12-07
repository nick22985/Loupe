package com.nick22985.packtools;

import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.UiHost;
import com.nick22985.lib.util.TextResolveUtil;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record ReportRow(boolean heading, int indent, Text label, int labelColor, Text detail, Text value, Text change, int changeColor) {
	public static ReportRow heading(Text label) {
		return new ReportRow(true, 0, label, Theme.YELLOW, Text.EMPTY, Text.EMPTY, Text.EMPTY, Theme.LABEL);
	}

	public static ReportRow of(int indent, Text label, int labelColor, Text detail, Text value, Text change, int changeColor) {
		return new ReportRow(false, indent, label, labelColor, detail, value, change, changeColor);
	}

	public String plain(UiHost host) {
		StringBuilder out = new StringBuilder("  ".repeat(this.indent)).append(TextResolveUtil.resolve(this.label, host));
		for (Text part : List.of(this.detail, this.value, this.change)) {
			if (!part.isEmpty()) {
				out.append("  ").append(TextResolveUtil.resolve(part, host));
			}
		}
		return out.toString();
	}

	public String markdown(UiHost host) {
		if (this.heading) {
			return "### " + TextResolveUtil.resolve(this.label, host);
		}
		StringBuilder out = new StringBuilder("  ".repeat(this.indent)).append("- ").append(TextResolveUtil.resolve(this.label, host));
		List<String> parts = new ArrayList<>();
		for (Text part : List.of(this.value, this.detail)) {
			if (!part.isEmpty()) {
				parts.add(TextResolveUtil.resolve(part, host));
			}
		}
		if (!parts.isEmpty()) {
			out.append(": ").append(String.join(", ", parts));
		}
		if (!this.change.isEmpty()) {
			out.append(" (").append(TextResolveUtil.resolve(this.change, host)).append(')');
		}
		return out.toString();
	}
}
