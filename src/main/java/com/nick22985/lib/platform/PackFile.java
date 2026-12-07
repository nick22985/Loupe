package com.nick22985.lib.platform;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record PackFile(String path, long size, int width, int height, String text, long hash) {
}
