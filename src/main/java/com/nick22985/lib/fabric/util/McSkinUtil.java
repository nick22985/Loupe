package com.nick22985.lib.fabric.util;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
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
	private static final Pattern USERNAME = Pattern.compile("\\w{3,16}");
	private static final long SPACING_MS = 1500;
	private static final long TIMEOUT_S = 30;
	private static final Deque<String> QUEUE = new ArrayDeque<>();
	private static boolean busy;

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
		if (USERNAME.matcher(name).matches() && REQUESTED.add(key)) {
			queue(mc, name);
		}
		return null;
	}

	private static synchronized void queue(Minecraft mc, String name) {
		QUEUE.add(name);
		pump(mc);
	}

	private static synchronized void pump(Minecraft mc) {
		if (busy || QUEUE.isEmpty()) {
			return;
		}
		busy = true;
		String name = QUEUE.poll();
		fetch(mc, name, name.toLowerCase(Locale.ROOT))
			.orTimeout(TIMEOUT_S, TimeUnit.SECONDS)
			.exceptionally(error -> missing(name.toLowerCase(Locale.ROOT)))
			.whenComplete((ignored, error) -> CompletableFuture.delayedExecutor(SPACING_MS, TimeUnit.MILLISECONDS).execute(() -> next(mc)));
	}

	private static synchronized void next(Minecraft mc) {
		busy = false;
		pump(mc);
	}

	private static String online(PlayerInfo info) {
		//? if >=1.21.10 {
		return info.getSkin().body().texturePath().toString();
		//?} else if >=1.20.2 {
		/*return info.getSkin().texture().toString();
		*///?} else
		//return info.getSkinLocation().toString();
	}

	private static CompletableFuture<Void> fetch(Minecraft mc, String name, String key) {
		//? if >=1.21.10 {
		return CompletableFuture.supplyAsync(() -> mc.services().profileResolver().fetchByName(name))
			.thenComposeAsync(profile -> profile.isPresent()
				? mc.getSkinManager().get(profile.get()).thenAccept(skin -> RESOLVED.put(key, skin.map(loaded -> loaded.body().texturePath().toString()).orElse(MISSING)))
				: CompletableFuture.completedFuture(missing(key)), mc);
		//?} else if >=1.21.4 {
		/*return SkullBlockEntity.fetchGameProfile(name)
			.thenComposeAsync(profile -> profile.isPresent()
				? mc.getSkinManager().getOrLoad(profile.get()).thenAccept(skin -> RESOLVED.put(key, skin.map(loaded -> loaded.texture().toString()).orElse(MISSING)))
				: CompletableFuture.completedFuture(missing(key)), mc);
		*///?} else if >=1.20.6 {
		/*return SkullBlockEntity.fetchGameProfile(name)
			.thenComposeAsync(profile -> profile.isPresent()
				? mc.getSkinManager().getOrLoad(profile.get()).thenAccept(skin -> RESOLVED.put(key, skin.texture().toString()))
				: CompletableFuture.completedFuture(missing(key)), mc);
		*///?} else
		//return CompletableFuture.completedFuture(missing(key));
	}

	private static Void missing(String key) {
		RESOLVED.put(key, MISSING);
		return null;
	}
}
