package com.nick22985.lib.platform;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record PackContents(String id, String title, String source, List<PackFile> files, String error, List<PackFile> loose, Map<String, Long> vanilla, Set<String> found) {
	public PackContents(String id, String title, String source, List<PackFile> files, String error) {
		this(id, title, source, files, error, List.of(), Map.of(), null);
	}
}
