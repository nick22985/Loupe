package com.nick22985.lib.platform;

import java.nio.file.Path;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record ScreenshotResult(Path path, String error) {
	public static ScreenshotResult saved(Path path) {
		return new ScreenshotResult(path, null);
	}

	public static ScreenshotResult failed(String error) {
		return new ScreenshotResult(null, error);
	}

	public boolean ok() {
		return this.path != null;
	}
}
