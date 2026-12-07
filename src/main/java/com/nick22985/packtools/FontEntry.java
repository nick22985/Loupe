package com.nick22985.packtools;

import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record FontEntry(String path, int providers, int glyphs, List<String> types) {
}
