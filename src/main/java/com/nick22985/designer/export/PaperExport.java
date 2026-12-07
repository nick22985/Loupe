package com.nick22985.designer.export;

import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record PaperExport(List<SourceFile> files, List<String> warnings) {
	public SourceFile main() {
		return this.files.get(0);
	}
}
