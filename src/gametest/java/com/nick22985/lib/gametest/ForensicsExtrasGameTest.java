package com.nick22985.lib.gametest;

import com.nick22985.forensics.api.Display;
import com.nick22985.forensics.api.ServerProfiles;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.highlights.HighlightSettings;
import com.nick22985.forensics.screenshots.ScreenshotTaker;
import com.nick22985.forensics.triggers.TriggerEngine;
import com.nick22985.forensics.triggers.TriggerSettings;
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.util.McTextUtil;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.module.Services;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.TextColor;
import com.nick22985.lib.text.TextSpan;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public class ForensicsExtrasGameTest implements FabricClientGameTest {
	private static final int TIMEOUT = 400;
	private static final String REGION_RULE = "WorldGuard region info";
	private static final String HIDE_RULE = "on Hide | system | * | 0 | display off | ^hide the overlay$";

	@Override
	public void runTest(ClientGameTestContext context) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		Services services = kernel.services();
		this.forget(services.get(ServerProfiles.class).path(Sessions.SINGLEPLAYER));
		FakeLogServer region = new FakeLogServer("region", args -> List.of("Region " + args));
		context.runOnClient(client -> {
			services.get(Sessions.class).clear(Sessions.SINGLEPLAYER);
			services.get(HighlightSettings.class).lines(List.of());
			services.get(TriggerEngine.class).settings().lines(TriggerSettings.SHIPPED);
		});
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
			context.waitTicks(20);
			world.getServer().runOnServer(region::install);
			context.waitTicks(20);

			this.run(context, kernel, "forensics highlight add red+ Gr(ief)er");
			this.run(context, kernel, "forensics highlight add aqua= at (\\d+ \\d+ \\d+)");
			world.getServer().runCommand("tellraw @a \"Griefer broke stone at 1 2 3\"");
			this.until(context, client -> this.spans(client, "Griefer broke stone").size() > 1, "The highlight rules never restyled the line");
			List<TextSpan> spans = context.computeOnClient(client -> this.spans(client, "Griefer broke stone"));
			if (!this.styled(spans, "Griefer", TextColor.of(Formatting.RED), true) || !this.styled(spans, "1 2 3", TextColor.of(Formatting.AQUA), false)
				|| this.styled(spans, "at", TextColor.of(Formatting.AQUA), false)) {
				throw new AssertionError("Highlighted spans were " + spans);
			}
			this.run(context, kernel, "forensics highlight test Griefer was here");
			this.run(context, kernel, "forensics highlight");
			context.takeScreenshot("forensics-highlights");
			this.run(context, kernel, "forensics highlight remove 2");
			if (context.computeOnClient(client -> services.get(HighlightSettings.class).lines().size()) != 1) {
				throw new AssertionError("/forensics highlight remove didn't remove the rule");
			}

			this.run(context, kernel, "forensics trigger enable " + REGION_RULE);
			world.getServer().runCommand("tellraw @a \"Applicable regions: spawn\"");
			this.until(context, client -> region.received().contains("info spawn"), "The region trigger never ran /region info spawn");
			context.waitTicks(30);
			world.getServer().runCommand("tellraw @a \"Applicable regions: spawn\"");
			context.waitTicks(30);
			if (region.received().size() != 1) {
				throw new AssertionError("The region trigger ignored its cooldown: " + region.received());
			}
			this.run(context, kernel, "forensics trigger here off " + REGION_RULE);
			world.getServer().runCommand("tellraw @a \"Applicable regions: market\"");
			context.waitTicks(30);
			if (region.received().contains("info market")) {
				throw new AssertionError("The region trigger ran after being switched off here");
			}
			this.run(context, kernel, "forensics trigger here inherit " + REGION_RULE);

			context.runOnClient(client -> {
				services.get(TriggerEngine.class).settings().add(HIDE_RULE);
				services.get(Display.class).shown(true);
			});
			world.getServer().runCommand("tellraw @a \"hide the overlay\"");
			this.until(context, client -> !services.get(Display.class).shown(), "The display trigger never hid the overlay");
			context.runOnClient(client -> services.get(Display.class).shown(true));
			this.run(context, kernel, "forensics trigger test Applicable regions: north");
			if (!this.chatContains(context, "region info north")) {
				throw new AssertionError("/forensics trigger test didn't show the filled command");
			}
			this.run(context, kernel, "forensics trigger");
			context.takeScreenshot("forensics-triggers");

			Path before = context.computeOnClient(client -> services.get(ScreenshotTaker.class).last());
			this.run(context, kernel, "forensics screenshot Griefer");
			this.until(context, client -> {
				Path last = services.get(ScreenshotTaker.class).last();
				return last != null && !last.equals(before) && Files.isRegularFile(last);
			}, "/forensics screenshot never saved a file");
			Path shot = context.computeOnClient(client -> services.get(ScreenshotTaker.class).last());
			if (!shot.getParent().getFileName().toString().equals("Griefer")) {
				throw new AssertionError("The screenshot wasn't put in the player folder: " + shot);
			}
			if (!this.chatContains(context, "Saved screenshot Griefer/")) {
				throw new AssertionError("The screenshot link never reached chat: " + context.computeOnClient(this::chat));
			}
			this.forget(shot);
			this.forget(shot.getParent());

			if (this.chatContains(context, "Unknown") || this.chatContains(context, "forensics.forensics-")) {
				throw new AssertionError("A command failed or a message wasn't translated: " + context.computeOnClient(this::chat));
			}
		} finally {
			context.runOnClient(client -> {
				services.get(HighlightSettings.class).lines(List.of());
				services.get(TriggerEngine.class).settings().lines(TriggerSettings.SHIPPED);
				kernel.config().save();
			});
		}
	}

	private boolean styled(List<TextSpan> spans, String text, TextColor colour, boolean bold) {
		for (TextSpan span : spans) {
			if (span.text().equals(text) && colour.equals(span.style().color()) && Boolean.TRUE.equals(span.style().bold()) == bold) {
				return true;
			}
		}
		return false;
	}

	private List<TextSpan> spans(Minecraft client, String start) {
		for (Component component : this.messages(client)) {
			if (component.getString().startsWith(start)) {
				return McTextUtil.fromMc(component).flatten();
			}
		}
		return List.of();
	}

	private void run(ClientGameTestContext context, Kernel kernel, String command) {
		context.runOnClient(client -> kernel.platform().client().commands().send(command));
		context.waitTicks(15);
	}

	private void until(ClientGameTestContext context, Predicate<Minecraft> check, String failure) {
		for (int i = 0; i < TIMEOUT; i++) {
			if (context.computeOnClient(check::test)) {
				return;
			}
			context.waitTicks(1);
		}
		throw new AssertionError(failure + "; chat was " + context.computeOnClient(this::chat));
	}

	private boolean chatContains(ClientGameTestContext context, String text) {
		return context.computeOnClient(client -> this.chat(client).stream().anyMatch(line -> line.contains(text)));
	}

	private List<String> chat(Minecraft client) {
		List<String> lines = new ArrayList<>();
		for (Component component : this.messages(client)) {
			lines.add(component.getString());
		}
		return lines;
	}

	private List<Component> messages(Minecraft client) {
		//? if >=26.2 {
		ChatComponent chat = client.gui.hud.getChat();
		//?} else
		//ChatComponent chat = client.gui.getChat();
		List<Component> messages = new ArrayList<>();
		try {
			Field field = ChatComponent.class.getDeclaredField("allMessages");
			field.setAccessible(true);
			for (Object message : (List<?>) field.get(chat)) {
				Method content = message.getClass().getMethod("content");
				messages.add((Component) content.invoke(message));
			}
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("Couldn't read the chat", e);
		}
		return messages;
	}

	private void forget(Path path) {
		try {
			Files.deleteIfExists(path);
		} catch (IOException e) {
			throw new AssertionError("Couldn't delete " + path, e);
		}
	}
}
