package com.nick22985.lib.platform;

import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record PackContents(String id, String title, String source, List<PackFile> files, String error) {
}
