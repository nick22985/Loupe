package com.nick22985.lib.fabric;

import com.nick22985.lib.data.GameVersion;
import com.nick22985.lib.fabric.util.McVersionUtil;
import com.nick22985.lib.platform.GameInfo;
import com.nick22985.lib.platform.ModFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class FabricGameInfo implements GameInfo {
	public static final String MOD_ID = "nick22985lib";

	@Override
	public GameVersion version() {
		return McVersionUtil.current();
	}

	@Override
	public String versionName() {
		return McVersionUtil.name();
	}

	@Override
	public Path configDir() {
		return FabricLoader.getInstance().getConfigDir().resolve(MOD_ID);
	}

	@Override
	public Path gameDir() {
		return FabricLoader.getInstance().getGameDir();
	}

	@Override
	public boolean isModLoaded(String modId) {
		return FabricLoader.getInstance().isModLoaded(modId);
	}

	@Override
	public boolean isDevelopment() {
		return FabricLoader.getInstance().isDevelopmentEnvironment();
	}

	@Override
	public String modVersion() {
		return FabricLoader.getInstance().getModContainer(MOD_ID).map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("unknown");
	}

	@Override
	public ModFile modFile(String modId) {
		ModContainer mod = FabricLoader.getInstance().getModContainer(modId).orElse(null);
		if (mod == null) {
			return null;
		}
		String version = mod.getMetadata().getVersion().getFriendlyString();
		try {
			ModOrigin origin = mod.getOrigin();
			if (origin.getKind() != ModOrigin.Kind.PATH) {
				return new ModFile(modId, version, null);
			}
			List<Path> paths = origin.getPaths();
			Path path = paths.size() == 1 && Files.isRegularFile(paths.get(0)) ? paths.get(0) : null;
			return new ModFile(modId, version, path);
		} catch (UnsupportedOperationException | LinkageError e) {
			return new ModFile(modId, version, null);
		}
	}

	@Override
	public boolean isClient() {
		return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
	}
}
