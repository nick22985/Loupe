package com.nick22985.lib.update;

import java.io.IOException;
import java.nio.file.Path;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public interface AssetDownloader {
	void download(ReleaseAsset asset, Path out) throws IOException, InterruptedException;
}
