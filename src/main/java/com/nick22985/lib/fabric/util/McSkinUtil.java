package com.nick22985.lib.fabric.util;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
//? if >=1.20.6 && <1.21.10
//import net.minecraft.world.level.block.entity.SkullBlockEntity;

/**
 * @author nick22985 Created on 12/3/26 for NBT-Editor
 */
public final class McSkinUtil {
	private static final String MISSING = "";
	private static final Map<String, String> RESOLVED = new ConcurrentHashMap<>();
	private static final Set<String> REQUESTED = ConcurrentHashMap.newKeySet();

	private McSkinUtil() {
	}

	public static String texture(String name) {
		if (name == null || name.isEmpty()) {
			return null;
		}
		Minecraft mc = Minecraft.getInstance();
		ClientPacketListener connection = mc.getConnection();
		PlayerInfo info = connection == null ? null : connection.getPlayerInfo(name);
		if (info != null) {
			return online(info);
		}
		String key = name.toLowerCase(Locale.ROOT);
		String known = RESOLVED.get(key);
		if (known != null) {
			return known.isEmpty() ? null : known;
		}
		if (REQUESTED.add(key)) {
			fetch(mc, name, key);
		}
		return null;
	}

	private static String online(PlayerInfo info) {
		//? if >=1.21.10 {
		return info.getSkin().body().texturePath().toString();
		//?} else if >=1.20.2 {
		/*return info.getSkin().texture().toString();
		*///?} else
		//return info.getSkinLocation().toString();
	}

	private static void fetch(Minecraft mc, String name, String key) {
		//? if >=1.21.10 {
		CompletableFuture.supplyAsync(() -> mc.services().profileResolver().fetchByName(name))
			.thenAcceptAsync(profile -> profile.ifPresentOrElse(found -> mc.getSkinManager().get(found)
				.thenAccept(skin -> RESOLVED.put(key, skin.map(loaded -> loaded.body().texturePath().toString()).orElse(MISSING))), () -> RESOLVED.put(key, MISSING)), mc)
			.exceptionally(error -> missing(key));
		//?} else if >=1.21.4 {
		/*SkullBlockEntity.fetchGameProfile(name)
			.thenAcceptAsync(profile -> profile.ifPresentOrElse(found -> mc.getSkinManager().getOrLoad(found)
				.thenAccept(skin -> RESOLVED.put(key, skin.map(loaded -> loaded.texture().toString()).orElse(MISSING))), () -> RESOLVED.put(key, MISSING)), mc)
			.exceptionally(error -> missing(key));
		*///?} else if >=1.20.6 {
		/*SkullBlockEntity.fetchGameProfile(name)
			.thenAcceptAsync(profile -> profile.ifPresentOrElse(found -> mc.getSkinManager().getOrLoad(found)
				.thenAccept(skin -> RESOLVED.put(key, skin.texture().toString())), () -> RESOLVED.put(key, MISSING)), mc)
			.exceptionally(error -> missing(key));
		*///?} else
		//RESOLVED.put(key, MISSING);
	}

	private static Void missing(String key) {
		RESOLVED.put(key, MISSING);
		return null;
	}
}
