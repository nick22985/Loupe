package com.nick22985.lib.platform;

import java.nio.file.Path;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public record ModFile(String id, String version, Path path) {
}
