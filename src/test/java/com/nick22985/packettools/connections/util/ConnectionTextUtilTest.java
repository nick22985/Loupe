package com.nick22985.packettools.connections.util;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * @author nick22985 Created on 12/15/26 for NBT-Editor
 */
class ConnectionTextUtilTest {
	@Test
	void prefersModClassOverMixinFrames() {
		List<String> stack = List.of(
			"knot//net.minecraft.network.Connection.<init>(Connection.java:93)",
			"knot//net.minecraft.client.Minecraft.handler$zeb000$labymod$tick(Minecraft.java:5260)",
			"knot//net.labymod.core.client.gui.ServerJoin.join(ServerJoin.java:40)",
			"java.base/java.lang.Thread.run(Thread.java:1583)");
		assertEquals("net.labymod.core.client.gui.ServerJoin.join", ConnectionTextUtil.origin(stack));
	}

	@Test
	void fallsBackToMixinFrame() {
		List<String> stack = List.of(
			"knot//net.minecraft.network.Connection.<init>(Connection.java:93)",
			"knot//net.minecraft.client.Minecraft.handler$zeb000$fabric-client-gametest-api-v1$postRunTasksHook(Minecraft.java:5260)",
			"knot//net.minecraft.client.main.Main.main(Main.java:292)");
		assertEquals("fabric-client-gametest-api-v1 mixin in Minecraft.postRunTasksHook", ConnectionTextUtil.origin(stack));
	}

	@Test
	void vanillaStackHasNoOrigin() {
		assertNull(ConnectionTextUtil.origin(List.of("knot//net.minecraft.client.gui.screens.ConnectScreen$1.run(ConnectScreen.java:120)", "java.base/java.lang.Thread.run(Thread.java:1583)")));
	}
}
