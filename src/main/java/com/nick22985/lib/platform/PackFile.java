package com.nick22985.lib.platform;

import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record PackFile(String path, long size, int width, int height, String text, long hash, List<String> refs, String error, int channels) {
	public PackFile(String path, long size, int width, int height, String text, long hash) {
		this(path, size, width, height, text, hash, List.of(), null, 0);
	}
}
