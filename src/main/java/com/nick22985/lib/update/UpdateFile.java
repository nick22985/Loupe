package com.nick22985.lib.update;

import java.nio.file.Path;
import java.util.List;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public record UpdateFile(List<Path> old, ReleaseAsset asset, Path target) {
}
