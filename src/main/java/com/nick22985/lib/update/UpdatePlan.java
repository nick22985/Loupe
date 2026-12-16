package com.nick22985.lib.update;

import java.util.List;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public record UpdatePlan(Release release, List<UpdateFile> files, List<String> missing) {
	public boolean installable() {
		return !this.files.isEmpty();
	}
}
