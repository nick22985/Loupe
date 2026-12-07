package com.nick22985.designer.export;

import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class CodeWriter {
	private final List<String> lines = new ArrayList<>();
	private int depth;

	public CodeWriter line(String text) {
		this.lines.add(text.isEmpty() ? "" : "\t".repeat(this.depth) + text);
		return this;
	}

	public CodeWriter open(String text) {
		this.line(text + " {");
		this.depth++;
		return this;
	}

	public CodeWriter close() {
		this.depth--;
		return this.line("}");
	}

	public CodeWriter blank() {
		if (!this.lines.isEmpty() && !this.lines.get(this.lines.size() - 1).isEmpty()) {
			this.lines.add("");
		}
		return this;
	}

	public CodeWriter append(CodeWriter other) {
		for (String line : other.lines) {
			this.line(line);
		}
		return this;
	}

	public boolean isEmpty() {
		return this.lines.isEmpty();
	}

	@Override
	public String toString() {
		return String.join("\n", this.lines) + "\n";
	}
}
