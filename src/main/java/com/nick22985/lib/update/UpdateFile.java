package com.nick22985.lib.update;

import com.nick22985.lib.platform.ModFile;
import java.nio.file.Path;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public record UpdateFile(ModFile installed, ReleaseAsset asset, Path target) {
}
