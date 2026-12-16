package com.nick22985.lib.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.ui.HostScreen;
import com.nick22985.lib.fabric.util.McIdUtil;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.platform.AtlasInfo;
import com.nick22985.lib.platform.PackContents;
import com.nick22985.lib.platform.ReloadReport;
import com.nick22985.lib.ui.UiScreen;
import com.nick22985.lib.ui.Widget;
import com.nick22985.lib.ui.WidgetGroup;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.PopoverMenu;
import com.nick22985.lib.ui.widget.Segmented;
import com.nick22985.lib.util.TextResolveUtil;
import com.nick22985.packtools.PackIssue;
import com.nick22985.packtools.PackSummary;
import com.nick22985.packtools.util.PackSummaryUtil;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public class PacksGameTest implements FabricClientGameTest {
	private static final String PACK = "loupe-test";
	private static final String PACK_ID = "file/" + PACK;
	//? if >=1.21.9 {
	private static final String MCMETA = "{\"pack\":{\"description\":\"Loupe test pack\",\"min_format\":97,\"max_format\":97}}";
	//?} else
	//private static final String MCMETA = "{\"pack\":{\"description\":\"Loupe test pack\",\"pack_format\":46,\"supported_formats\":[46,99]}}";
	private static final String FONT = "{\"providers\":[{\"type\":\"space\",\"advances\":{\"\\uF801\":-1,\"\\uF802\":-2}}]}";
	private static final String ANIMATION = "{\"animation\":{\"frametime\":2}}";
	private static final String BROKEN = "{\"parent\": ";
	private static final String ITEM = "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"minecraft:item/stick\"}}";
	private static final String GEM = "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"demo:item/gone\"}}";
	private static final String ITEM_REFORMATTED = "{\n  \"model\": {\n    \"model\": \"minecraft:item/stick\",\n    \"type\": \"minecraft:model\"\n  }\n}\n";

	@Override
	public void runTest(ClientGameTestContext context) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		int startup = context.computeOnClient(client -> kernel.platform().client().packs().reloads().size());
		if (startup == 0) {
			throw new AssertionError("The startup resource load wasn't recorded");
		}
		Path folder = context.computeOnClient(client -> client.getResourcePackDirectory().resolve(PACK));
		byte[] stick = context.computeOnClient(client -> {
			try (InputStream in = client.getResourceManager().open(McIdUtil.of("minecraft", "textures/item/stick.png"))) {
				return in.readAllBytes();
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		});
		this.writePack(folder, stick);
		try {
			this.reload(context, true);
			ReloadReport report = context.computeOnClient(client -> kernel.platform().client().packs().reloads().get(0));
			if (!report.packs().contains(PACK_ID)) {
				throw new AssertionError("The reload didn't list the test pack: " + report.packs());
			}
			if (report.stages().isEmpty()) {
				throw new AssertionError("The reload has no stage timings");
			}
			AtlasInfo blocks = report.atlases().stream().filter(atlas -> atlas.id().contains("blocks")).findFirst()
				.orElseThrow(() -> new AssertionError("No blocks atlas in " + report.atlases().stream().map(AtlasInfo::id).toList()));
			if (!blocks.mipDropped() || blocks.limiting().stream().noneMatch(sprite -> sprite.startsWith("demo:block/odd"))) {
				throw new AssertionError("The 24x24 sprite wasn't blamed for the mip drop: " + blocks);
			}
			List<PackContents> scanned = context.computeOnClient(client -> kernel.platform().client().packs().scan()).join();
			PackSummary summary = scanned.stream().filter(pack -> pack.id().equals(PACK_ID)).map(PackSummaryUtil::summarize).findFirst()
				.orElseThrow(() -> new AssertionError("The scan missed the test pack: " + scanned.stream().map(PackContents::id).toList()));
			if (summary.textures() != 6 || summary.pixels() != 24 * 24 + 512 * 256 * 2 + 2048 * 128 + 16 * 128 + 16 * 16 || summary.glyphs() != 2) {
				throw new AssertionError("Wrong pack summary " + summary);
			}
			if (summary.total(PackIssue.LARGE) == null || summary.total(PackIssue.DUPLICATE) == null || summary.issues(PackIssue.ANIMATED).stream().noneMatch(issue -> issue.amount() == 8)
				|| summary.issues(PackIssue.DUPLICATE_CONFIG).stream().noneMatch(issue -> issue.paths().containsAll(List.of("demo:items/stick_a.json", "demo:items/stick_b.json")))) {
				throw new AssertionError("The pack checks missed the large, copied or animated texture or the copied config: " + summary.issues());
			}
			Map<String, String> expected = Map.of(PackIssue.BROKEN, "demo:models/item/broken.json", PackIssue.MISSING, "demo:textures/item/gone.png", PackIssue.JUNK, ".DS_Store",
				PackIssue.INVALID_PATH, "assets/demo/textures/item/Gem Big.png", PackIssue.STEREO, "demo:sounds/block/hum.ogg", PackIssue.VANILLA, "minecraft:textures/item/stick.png",
				PackIssue.UNUSED, "demo:textures/block/odd.png");
			for (Map.Entry<String, String> entry : expected.entrySet()) {
				if (summary.issues(entry.getKey()).stream().noneMatch(issue -> issue.paths().get(0).equals(entry.getValue()))) {
					throw new AssertionError("The " + entry.getKey() + " check missed " + entry.getValue() + ": " + summary.issues(entry.getKey()));
				}
			}
			if (summary.issues(PackIssue.UNUSED).stream().anyMatch(issue -> issue.paths().get(0).contains("stick"))) {
				throw new AssertionError("A texture that replaces a vanilla one was called unused: " + summary.issues(PackIssue.UNUSED));
			}
			if (report.diagnostics().messages().stream().noneMatch(message -> message.text().contains("broken"))) {
				throw new AssertionError("The broken model and item weren't logged during the reload: " + report.diagnostics().messages());
			}
			try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
				context.waitTicks(20);
				context.runOnClient(client -> kernel.platform().client().commands().send("packs"));
				context.waitTicks(40);
				String shown = context.computeOnClient(client -> this.screen(client) instanceof HostScreen host ? host.ui().getClass().getSimpleName() : null);
				if (!"PacksScreen".equals(shown)) {
					throw new AssertionError("/packs opened " + shown);
				}
				context.takeScreenshot("packs-summary");
				this.clickSegment(context, 1);
				context.takeScreenshot("packs-problems");
				this.clickSegment(context, 2);
				context.takeScreenshot("packs-stages");
				this.clickSegment(context, 3);
				context.takeScreenshot("packs-atlases");
				this.clickSegment(context, 4);
				context.takeScreenshot("packs-packs");
				this.clickButton(context, "Copy");
				context.takeScreenshot("packs-copy-menu");
				this.clickMenuOption(context, 1);
				String agent = context.computeOnClient(client -> kernel.platform().client().system().clipboard());
				for (String part : List.of("# Minecraft resource reload report", "## Setup", "- Minecraft: ", "## Last reloads, newest first", "| Started |", "### Problems", "texture of 512×512 or more",
					"stored more than once", "2 configs stored more than once", "1 referenced file doesn't exist", "unchanged copy of vanilla", "### Log (", "### Atlases", PACK_ID)) {
					if (!agent.contains(part)) {
						throw new AssertionError("The AI agent report is missing " + part + ":\n" + agent);
					}
				}
				this.save(Path.of("screenshots", "packs-agent.md"), agent);
				context.setScreen(() -> null);
				context.waitTicks(2);
			}
		} finally {
			this.reload(context, false);
			this.delete(folder);
		}
	}

	private void reload(ClientGameTestContext context, boolean with) {
		CompletableFuture<Void> done = context.computeOnClient(client -> {
			client.getResourcePackRepository().reload();
			if (with) {
				client.getResourcePackRepository().addPack(PACK_ID);
			} else {
				client.getResourcePackRepository().removePack(PACK_ID);
			}
			return client.reloadResourcePacks();
		});
		context.waitFor(client -> done.isDone(), 2400);
		context.waitTicks(60);
	}

	private void clickSegment(ClientGameTestContext context, int index) {
		double[] point = context.computeOnClient(client -> {
			UiScreen ui = ((HostScreen) this.screen(client)).ui();
			Widget widget = ui.children().stream().filter(Segmented.class::isInstance).findFirst().orElseThrow(() -> new AssertionError("No view switch"));
			double scale = client.getWindow().getGuiScale();
			return new double[] {(widget.x() + widget.width() * (index * 2 + 1) / 10.0) * scale, (widget.y() + widget.height() / 2.0) * scale};
		});
		context.getInput().setCursorPos(point[0], point[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(5);
	}

	private void clickButton(ClientGameTestContext context, String label) {
		double[] point = context.computeOnClient(client -> {
			UiScreen ui = ((HostScreen) this.screen(client)).ui();
			Button widget = this.button(ui, label);
			if (widget == null) {
				throw new AssertionError("No " + label + " button");
			}
			double scale = client.getWindow().getGuiScale();
			return new double[] {(widget.x() + widget.width() / 2.0) * scale, (widget.y() + widget.height() / 2.0) * scale};
		});
		this.click(context, point);
	}

	private Button button(WidgetGroup group, String label) {
		for (Widget child : group.children()) {
			if (child instanceof Button button && button.visible() && TextResolveUtil.resolve(button.label(), group.host()).equals(label)) {
				return button;
			}
			if (child instanceof WidgetGroup inner) {
				Button found = this.button(inner, label);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	private void clickMenuOption(ClientGameTestContext context, int index) {
		double[] point = context.computeOnClient(client -> {
			UiScreen ui = ((HostScreen) this.screen(client)).ui();
			if (!(ui.topOverlay() instanceof PopoverMenu menu)) {
				throw new AssertionError("No menu open: " + ui.topOverlay());
			}
			double scale = client.getWindow().getGuiScale();
			return new double[] {(menu.x() + menu.width() / 2.0) * scale, (menu.y() + 2 + index * 12 + 6) * scale};
		});
		this.click(context, point);
	}

	private void click(ClientGameTestContext context, double[] point) {
		context.getInput().setCursorPos(point[0], point[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(5);
	}

	private void save(Path path, String text) {
		try {
			Files.createDirectories(path.getParent());
			Files.writeString(path, text, StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private void writePack(Path folder, byte[] stick) {
		try {
			Path assets = folder.resolve("assets/demo");
			Files.createDirectories(assets.resolve("textures/block"));
			Files.createDirectories(assets.resolve("textures/gui"));
			Files.createDirectories(assets.resolve("font"));
			Files.createDirectories(assets.resolve("models/item"));
			Files.createDirectories(assets.resolve("items"));
			Files.writeString(folder.resolve("pack.mcmeta"), MCMETA, StandardCharsets.UTF_8);
			Files.writeString(assets.resolve("font/icons.json"), FONT, StandardCharsets.UTF_8);
			ImageIO.write(new BufferedImage(24, 24, BufferedImage.TYPE_INT_ARGB), "png", assets.resolve("textures/block/odd.png").toFile());
			ImageIO.write(new BufferedImage(512, 256, BufferedImage.TYPE_INT_ARGB), "png", assets.resolve("textures/gui/wide.png").toFile());
			Files.copy(assets.resolve("textures/gui/wide.png"), assets.resolve("textures/gui/copy.png"));
			ImageIO.write(new BufferedImage(2048, 128, BufferedImage.TYPE_INT_ARGB), "png", assets.resolve("textures/gui/huge.png").toFile());
			ImageIO.write(new BufferedImage(16, 128, BufferedImage.TYPE_INT_ARGB), "png", assets.resolve("textures/block/flame.png").toFile());
			Files.writeString(assets.resolve("textures/block/flame.png.mcmeta"), ANIMATION, StandardCharsets.UTF_8);
			Files.writeString(assets.resolve("models/item/broken.json"), BROKEN, StandardCharsets.UTF_8);
			Files.writeString(assets.resolve("items/broken.json"), BROKEN, StandardCharsets.UTF_8);
			Files.writeString(assets.resolve("items/stick_a.json"), ITEM, StandardCharsets.UTF_8);
			Files.writeString(assets.resolve("items/stick_b.json"), ITEM_REFORMATTED, StandardCharsets.UTF_8);
			Files.writeString(assets.resolve("models/item/gem.json"), GEM, StandardCharsets.UTF_8);
			Files.writeString(folder.resolve(".DS_Store"), "junk", StandardCharsets.UTF_8);
			Files.createDirectories(assets.resolve("textures/item"));
			ImageIO.write(new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB), "png", assets.resolve("textures/item/Gem Big.png").toFile());
			Files.createDirectories(assets.resolve("sounds/block"));
			Files.write(assets.resolve("sounds/block/hum.ogg"), this.ogg(2));
			Path vanilla = folder.resolve("assets/minecraft/textures/item/stick.png");
			Files.createDirectories(vanilla.getParent());
			Files.write(vanilla, stick);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private byte[] ogg(int channels) {
		byte[] bytes = new byte[27 + 1 + 30];
		System.arraycopy("OggS".getBytes(StandardCharsets.US_ASCII), 0, bytes, 0, 4);
		bytes[26] = 1;
		bytes[27] = 30;
		bytes[28] = 1;
		System.arraycopy("vorbis".getBytes(StandardCharsets.US_ASCII), 0, bytes, 29, 6);
		bytes[28 + 11] = (byte) channels;
		return bytes;
	}

	private void delete(Path folder) {
		try (Stream<Path> files = Files.walk(folder)) {
			for (Path path : files.sorted(Comparator.reverseOrder()).toList()) {
				Files.deleteIfExists(path);
			}
		} catch (IOException ignored) {
		}
	}

	private Object screen(Minecraft client) {
		//? if >=26.2 {
		return client.gui.screen();
		//?} else
		//return client.screen;
	}
}
