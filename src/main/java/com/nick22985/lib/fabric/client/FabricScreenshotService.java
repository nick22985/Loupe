package com.nick22985.lib.fabric.client;

import com.nick22985.lib.platform.ScreenshotResult;
import com.nick22985.lib.platform.ScreenshotService;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class FabricScreenshotService implements ScreenshotService {
	private static final String FOLDER = "screenshots";

	@Override
	public Path directory() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve(FOLDER).toAbsolutePath().normalize();
	}

	@Override
	public void capture(String relativeName, Consumer<ScreenshotResult> done) {
		Minecraft minecraft = Minecraft.getInstance();
		Path directory = this.directory();
		Path target = directory.resolve(relativeName).normalize();
		if (!target.startsWith(directory) || target.equals(directory)) {
			done.accept(ScreenshotResult.failed("Screenshot names must stay inside " + directory));
			return;
		}
		try {
			Files.createDirectories(target.getParent());
		} catch (IOException e) {
			done.accept(ScreenshotResult.failed(e.getMessage()));
			return;
		}
		String name = directory.relativize(target).toString().replace(File.separatorChar, '/');
		Consumer<Component> finished = message -> minecraft.execute(() -> done.accept(Files.isRegularFile(target) ? ScreenshotResult.saved(target) : ScreenshotResult.failed(message.getString())));
		//? if >=26.2 {
		Screenshot.grab(minecraft.gameDirectory, name, minecraft.gameRenderer.mainRenderTarget(), 1, finished);
		//?} else if >=1.21.6 {
		/*Screenshot.grab(minecraft.gameDirectory, name, minecraft.getMainRenderTarget(), 1, finished);
		*///?} else
		//Screenshot.grab(minecraft.gameDirectory, name, minecraft.getMainRenderTarget(), finished);
	}
}
