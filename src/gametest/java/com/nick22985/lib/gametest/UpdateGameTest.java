package com.nick22985.lib.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.nick22985.lib.config.Setting;
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.ui.HostScreen;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.ui.UiScreen;
import com.nick22985.lib.ui.Widget;
import com.nick22985.lib.ui.WidgetGroup;
import com.nick22985.lib.ui.settings.SettingsScreen;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.update.Release;
import com.nick22985.lib.update.ReleaseAsset;
import com.nick22985.lib.update.UpdateChecker;
import com.nick22985.lib.update.UpdateFile;
import com.nick22985.lib.update.UpdatePlan;
import com.nick22985.lib.update.UpdateScreen;
import com.nick22985.lib.update.UpdateState;
import com.nick22985.lib.util.HexUtil;
import com.nick22985.lib.util.TextResolveUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
//? if >=1.20.4 {
import com.terraformersmc.modmenu.ModMenu;
import com.terraformersmc.modmenu.api.ModMenuApi;
//?}
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public class UpdateGameTest implements FabricClientGameTest {
	private static final String PROPERTY = "nick22985lib.updates.api";
	private static final String LIB = "nick22985lib";
	private static final String VERSION = "99.0.0-alpha.1";
	private static final String NOTES = "## Added\\n- **Auto updates** from GitHub releases\\n- A `/loupe update` command\\n\\n## Fixed\\n- Pick block in creative keeps the item data";
	private static final byte[] JAR = "new loupe jar".getBytes(StandardCharsets.UTF_8);

	@Override
	public void runTest(ClientGameTestContext context) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		UpdateChecker checker = kernel.services().get(UpdateChecker.class);
		Setting<Boolean> notify = checker.options().get(1);
		HttpServer server = this.serve();
		String base = "http://127.0.0.1:" + server.getAddress().getPort();
		System.setProperty(PROPERTY, base + "/releases");
		try {
			try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
				context.waitTicks(20);
				context.runOnClient(client -> kernel.platform().client().commands().send("loupe update"));
				this.await(context, "the /loupe update check", client -> this.ui(client) instanceof UpdateScreen && checker.checked() && checker.state() == UpdateState.IDLE);
				if (checker.plan() == null || !VERSION.equals(checker.plan().release().version())) {
					throw new AssertionError("The check didn't find " + VERSION + ": " + checker.checkError());
				}
				context.waitTicks(5);
				this.shot(context, "update-manual");
				context.setScreen(() -> null);
				context.waitTicks(5);
				//? if >=1.20.4 {
				context.runOnClient(client -> ModMenu.checkForUpdates());
				this.await(context, "ModMenu's update check", client -> ModMenu.MODS.get(LIB).hasUpdate());
				String link = ModMenu.MODS.get(LIB).getUpdateInfo().getDownloadLink();
				if (!checker.plan().release().page().equals(link)) {
					throw new AssertionError("ModMenu links " + link + " instead of the release page");
				}
				context.setScreen(() -> ModMenuApi.createModsScreen(null));
				context.waitTicks(10);
				this.shot(context, "update-modmenu");
				context.setScreen(() -> null);
				context.waitTicks(5);
				//?}

				context.runOnClient(client -> checker.check(true));
				context.waitTicks(30);
				this.shot(context, "update-chat");
				if (context.computeOnClient(this::ui) instanceof UpdateScreen) {
					throw new AssertionError("The automatic check opened the prompt in a world instead of linking it in chat");
				}

				context.runOnClient(client -> kernel.platform().client().commands().send("tools updates"));
				this.await(context, "/tools updates", client -> this.ui(client) instanceof UpdateScreen);
				context.waitTicks(5);
				this.shot(context, "update-tools");
				context.setScreen(() -> null);
				context.waitTicks(2);

				context.runOnClient(client -> kernel.platform().client().commands().send("loupe"));
				this.await(context, "the settings", client -> this.ui(client) instanceof SettingsScreen);
				context.runOnClient(client -> {
					SettingsScreen settings = (SettingsScreen) this.ui(client);
					this.set(SettingsScreen.class, settings, "tab", "updates");
					settings.rebuild();
				});
				context.waitTicks(5);
				this.shot(context, "update-settings");
				this.click(context, this.button(context, "Check now"));
				this.await(context, "Check now from the settings", client -> this.ui(client) instanceof UpdateScreen && checker.state() == UpdateState.IDLE);
				context.setScreen(() -> null);
				context.waitTicks(2);
				context.runOnClient(client -> notify.set(false));
			}

			this.await(context, "the title screen", client -> kernel.platform().client().screens().atTitle());
			context.runOnClient(client -> checker.check(true));
			this.await(context, "the quiet check", client -> checker.state() == UpdateState.IDLE);
			context.waitTicks(20);
			if (context.computeOnClient(this::ui) instanceof UpdateScreen) {
				throw new AssertionError("The prompt opened with notifications off");
			}
			context.runOnClient(client -> notify.set(true));
			context.runOnClient(client -> checker.check(true));
			this.await(context, "the title screen prompt", client -> this.ui(client) instanceof UpdateScreen);
			context.setScreen(() -> null);
			context.waitTicks(5);

			Path mods = Files.createDirectories(Path.of("update-gametest").toAbsolutePath());
			Path old = Files.writeString(mods.resolve("nbteditor-1.0.0-alpha.1+26.3.jar"), "old jar");
			Files.deleteIfExists(mods.resolve("nbteditor-" + VERSION + "+26.3.jar"));
			UpdatePlan plan = this.plan(base, old);
			context.runOnClient(client -> {
				this.set(UpdateChecker.class, checker, "plan", plan);
				kernel.platform().client().screens().open(new UpdateScreen(checker));
			});
			context.waitTicks(10);
			this.shot(context, "update-idle");
			this.click(context, this.button(context, "Update"));
			this.await(context, "the download to finish", client -> checker.state() == UpdateState.READY);
			context.waitTicks(5);
			this.shot(context, "update-ready");
			if (!Files.exists(old)) {
				throw new AssertionError("The old jar went away before the game closed");
			}
			context.runOnClient(client -> checker.apply());
			if (Files.exists(old) || !Files.exists(plan.files().get(0).target())) {
				throw new AssertionError("Applying the update didn't swap " + old.getFileName() + " for " + plan.files().get(0).target().getFileName());
			}
			Files.delete(plan.files().get(0).target());
			Files.delete(mods);
			context.setScreen(() -> null);
			context.waitTicks(2);
		} catch (IOException e) {
			throw new AssertionError(e);
		} finally {
			context.runOnClient(client -> notify.set(true));
			System.clearProperty(PROPERTY);
			server.stop(0);
		}
	}

	private void set(Class<?> owner, Object target, String name, Object value) {
		try {
			Field field = owner.getDeclaredField(name);
			field.setAccessible(true);
			field.set(target, value);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private HttpServer serve() {
		try {
			HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
			String sha = this.sha256(JAR);
			server.createContext("/releases", exchange -> {
				String base = "http://127.0.0.1:" + server.getAddress().getPort();
				String json = "[{\"tag_name\":\"v" + VERSION + "\",\"name\":\"Loupe " + VERSION + "\",\"draft\":false,\"prerelease\":true,\"html_url\":\"" + base + "/page\",\"body\":\"" + NOTES + "\",\"assets\":[{\"name\":\"nbteditor-" + VERSION + "+26.3.jar\",\"browser_download_url\":\"" + base + "/jar\",\"size\":" + JAR.length + ",\"digest\":\"sha256:" + sha + "\"}]}]";
				this.reply(exchange, json.getBytes(StandardCharsets.UTF_8));
			});
			server.createContext("/jar", exchange -> this.reply(exchange, JAR));
			server.start();
			return server;
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	private void reply(HttpExchange exchange, byte[] body) throws IOException {
		exchange.sendResponseHeaders(200, body.length);
		try (OutputStream out = exchange.getResponseBody()) {
			out.write(body);
		}
	}

	private UpdatePlan plan(String base, Path old) {
		ReleaseAsset asset = new ReleaseAsset("nbteditor-" + VERSION + "+26.3.jar", base + "/jar", JAR.length, this.sha256(JAR));
		Release release = new Release(VERSION, "Loupe " + VERSION, NOTES.replace("\\n", "\n"), base + "/page", true, List.of(asset));
		UpdateFile file = new UpdateFile(List.of(old), asset, old.resolveSibling(asset.name()));
		return new UpdatePlan(release, List.of(file), List.of("packtools"));
	}

	private String sha256(byte[] data) {
		try {
			return HexUtil.encode(MessageDigest.getInstance("SHA-256").digest(data));
		} catch (NoSuchAlgorithmException e) {
			throw new AssertionError(e);
		}
	}

	private void await(ClientGameTestContext context, String what, Predicate<Minecraft> done) {
		for (int i = 0; i < 200; i++) {
			if (context.computeOnClient(done::test)) {
				return;
			}
			context.waitTicks(2);
		}
		throw new AssertionError("Timed out waiting for " + what);
	}

	private void shot(ClientGameTestContext context, String name) {
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(2);
		context.takeScreenshot(name);
	}

	private void click(ClientGameTestContext context, double[] at) {
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
	}

	private double[] button(ClientGameTestContext context, String label) {
		return context.computeOnClient(client -> {
			UiScreen screen = this.ui(client);
			Button button = this.find(screen, label);
			if (button == null) {
				throw new AssertionError("Couldn't find the " + label + " button");
			}
			double scale = client.getWindow().getGuiScale();
			return new double[] {(button.x() + button.width() / 2.0) * scale, (button.y() + button.height() / 2.0) * scale};
		});
	}

	private Button find(WidgetGroup group, String label) {
		for (Widget child : group.children()) {
			if (child instanceof Button button && button.visible() && TextResolveUtil.resolve(button.label(), group.host()).equals(label)) {
				return button;
			}
			if (child instanceof WidgetGroup inner) {
				Button found = this.find(inner, label);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	private UiScreen ui(Minecraft client) {
		//? if >=26.2 {
		Object screen = client.gui.screen();
		//?} else
		//Object screen = client.screen;
		return screen instanceof HostScreen ? ((HostScreen) screen).ui() : null;
	}
}
