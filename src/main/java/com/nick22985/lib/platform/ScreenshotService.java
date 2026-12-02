package com.nick22985.lib.platform;

import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public interface ScreenshotService {
	Path directory();

	void capture(String relativeName, Consumer<ScreenshotResult> done);
}
