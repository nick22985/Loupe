package com.nick22985.lib.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.nick22985.designer.glyph.Anchor;
import com.nick22985.designer.glyph.Composed;
import com.nick22985.designer.glyph.Composition;
import com.nick22985.designer.glyph.Glyph;
import com.nick22985.designer.glyph.GlyphComposeUtil;
import com.nick22985.designer.glyph.Piece;
import com.nick22985.designer.glyph.Section;
import com.nick22985.designer.model.Design;
import com.nick22985.designer.model.Edition;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.model.PartGroup;
import com.nick22985.designer.model.PartKind;
import com.nick22985.designer.screen.DesignerScreen;
import com.nick22985.designer.screen.GlyphComposerScreen;
import com.nick22985.designer.util.ExportUtil;
import com.nick22985.designer.util.FormJsonUtil;
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.ui.HostScreen;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.platform.CapturedDialog;
import com.nick22985.lib.platform.DialogPreviewAction;
import com.nick22985.lib.platform.DialogPreviewEvent;
import com.nick22985.lib.platform.PacketMessage;
import com.nick22985.lib.text.ClickAction;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.JsonUtil;
import com.nick22985.lib.util.LegacyTextUtil;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public class DesignerGameTest implements FabricClientGameTest {
	private static final String SAY = "Say hi";
	private static final String LINK = "Click this text";
	private static final String CUSTOM = "Or this one";
	private static final String FONT = "loupe_glyph:icons";
	private static final String SERVER_DIALOG = "dialog show @a {type:\"minecraft:notice\",title:\"Server glyphs\",body:["
		+ "{type:\"minecraft:plain_message\",width:80,contents:[\"\",{text:\"\uE000\uF804\uE001\",font:\"loupe_glyph:icons\",color:\"white\",shadow_color:0},"
		+ "{text:\"\uE002\",font:\"loupe_glyph:icons_low\",color:\"white\",shadow_color:0,hover_event:{action:\"show_text\",value:\"Low\"}},"
		+ "{text:\"\\nHello\",click_event:{action:\"run_command\",command:\"/say hi\"}}]},"
		+ "{type:\"minecraft:item\",item:{id:\"minecraft:diamond_sword\",components:{\"minecraft:enchantment_glint_override\":true}}}]}";

	@Override
	public void runTest(ClientGameTestContext context) {
		Kernel kernel = LibRuntime.INSTANCE.kernel();
		if (!kernel.platform().client().dialogs().supported()) {
			return;
		}
		List<PacketMessage> packets = new CopyOnWriteArrayList<>();
		List<DialogPreviewEvent> events = new CopyOnWriteArrayList<>();
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(true)).create()) {
			context.waitTicks(20);
			context.runOnClient(client -> kernel.platform().client().commands().send("designer"));
			context.waitTicks(10);
			this.expectShown(context, "DesignerScreen", "/designer");

			context.runOnClient(client -> this.designer(client).replace(this.javaDesign()));
			context.waitTicks(5);
			context.takeScreenshot("designer-java");

			String json = context.computeOnClient(client -> ExportUtil.dialogJson(this.designer(client).design()));
			String again = context.computeOnClient(client -> {
				try {
					return ExportUtil.dialogJson(ExportUtil.read(json, Design.of()));
				} catch (Exception e) {
					throw new AssertionError("Import failed: " + e.getMessage(), e);
				}
			});
			if (!json.equals(again)) {
				throw new AssertionError("Dialog JSON changed after a round trip:\n" + json + "\n---\n" + again);
			}

			context.runOnClient(client -> this.designer(client).replace(this.formDesign("form")));
			context.waitTicks(5);
			context.takeScreenshot("designer-bedrock-simple");
			context.runOnClient(client -> this.designer(client).replace(this.formDesign("custom_form")));
			context.waitTicks(5);
			context.takeScreenshot("designer-bedrock-custom");
			String form = context.computeOnClient(client -> JsonUtil.write(FormJsonUtil.encode(this.designer(client).design())));
			String formAgain = context.computeOnClient(client -> {
				try {
					return JsonUtil.write(FormJsonUtil.encode(ExportUtil.read(form, Design.of())));
				} catch (Exception e) {
					throw new AssertionError("Form import failed: " + e.getMessage(), e);
				}
			});
			if (!form.equals(formAgain)) {
				throw new AssertionError("Form JSON changed after a round trip:\n" + form + "\n---\n" + formAgain);
			}
			String cumulus = context.computeOnClient(client -> ExportUtil.cumulus(this.designer(client).design()));
			if (!cumulus.contains("CustomForm.builder()") || !cumulus.contains(".stepSlider(")) {
				throw new AssertionError("Unexpected Cumulus code:\n" + cumulus);
			}

			context.runOnClient(client -> this.designer(client).replace(this.javaDesign()));
			context.waitTicks(5);
			context.runOnClient(client -> kernel.platform().client().packets().watch(name -> true, packets::add));
			String error = context.computeOnClient(client -> kernel.platform().client().dialogs().open(json, events::add));
			if (error != null) {
				throw new AssertionError("The game rejected the dialog: " + error + "\n" + json);
			}
			context.waitTicks(10);
			String shown = context.computeOnClient(client -> this.screen(client) == null ? null : this.screen(client).getClass().getSimpleName());
			if (shown == null || !shown.contains("Dialog")) {
				throw new AssertionError("Test in game opened " + shown);
			}
			context.takeScreenshot("designer-dialog");

			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitTicks(5);
			this.expectShown(context, "DesignerScreen", "closing the dialog with escape");
			String small = context.computeOnClient(client -> ExportUtil.dialogJson(this.clickDesign()));
			String smallError = context.computeOnClient(client -> kernel.platform().client().dialogs().open(small, events::add));
			if (smallError != null) {
				throw new AssertionError("The game rejected the small dialog: " + smallError + "\n" + small);
			}
			context.waitTicks(10);
			this.click(context, LINK);
			if (events.stream().noneMatch(event -> event.action() == DialogPreviewAction.COMMAND && event.value().contains("say text"))) {
				throw new AssertionError("The text click didn't report its command, saw " + events);
			}
			this.click(context, CUSTOM);
			if (events.stream().noneMatch(event -> event.action() == DialogPreviewAction.CUSTOM && event.value().equals("designer:test"))) {
				throw new AssertionError("The text click didn't report its custom action, saw " + events);
			}
			this.expectDialog(context, "clicking text");
			this.click(context, SAY);
			if (events.stream().noneMatch(event -> event.action() == DialogPreviewAction.COMMAND && event.value().contains("say hi"))) {
				throw new AssertionError("The dialog button didn't report its command, saw " + events);
			}
			if (packets.stream().anyMatch(message -> !message.incoming() && (message.name().equals("minecraft:chat_command") || message.name().equals("minecraft:chat_command_signed") || message.name().equals("minecraft:custom_click_action")))) {
				throw new AssertionError("The dialog test sent something to the server");
			}
			this.expectDialog(context, "a button with after_action none");
			context.getInput().pressKey(InputConstants.KEY_ESCAPE);
			context.waitTicks(5);
			this.expectShown(context, "DesignerScreen", "closing the dialog");
			this.captureAndCompose(context, world, kernel, events);
			this.templates(context, kernel, events);
			context.setScreen(() -> null);
			context.waitTicks(2);
		}
	}

	private void captureAndCompose(ClientGameTestContext context, TestSingleplayerContext world, Kernel kernel, List<DialogPreviewEvent> events) {
		context.setScreen(() -> null);
		context.waitTicks(2);
		world.getServer().runCommand(SERVER_DIALOG);
		context.waitTicks(20);
		this.expectDialog(context, "/dialog show");
		context.takeScreenshot("designer-server-dialog");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
		List<CapturedDialog> captured = context.computeOnClient(client -> kernel.platform().client().dialogs().captured());
		if (captured.isEmpty() || !captured.get(0).json().contains(FONT)) {
			throw new AssertionError("The server dialog wasn't captured, saw " + captured);
		}
		Design imported = context.computeOnClient(client -> {
			try {
				return ExportUtil.read(captured.get(0).json(), Design.of());
			} catch (Exception e) {
				throw new AssertionError("Captured import failed: " + e.getMessage() + "\n" + captured.get(0).json(), e);
			}
		});
		Part item = this.first(imported, PartKind.ITEM);
		if (!item.string("components").contains("enchantment_glint_override")) {
			throw new AssertionError("The item lost its components: " + item.string("components"));
		}
		if (this.first(imported, PartKind.MESSAGE).text("contents").flatten().stream().noneMatch(span -> FONT.equals(span.style().font()))) {
			throw new AssertionError("The message lost its font: " + this.first(imported, PartKind.MESSAGE).text("contents"));
		}

		context.runOnClient(client -> kernel.platform().client().commands().send("designer"));
		context.waitTicks(10);
		this.expectShown(context, "DesignerScreen", "/designer after the server dialog");
		context.runOnClient(client -> {
			DesignerScreen designer = this.designer(client);
			designer.replace(imported);
			designer.compose(this.first(designer.design(), PartKind.MESSAGE), "contents");
		});
		context.waitTicks(10);
		this.expectShown(context, "GlyphComposerScreen", "the glyph composer");
		int read = context.computeOnClient(client -> this.composer(client).composition().pieces().size());
		if (read != 4) {
			throw new AssertionError("The composer read " + read + " pieces from the captured message");
		}
		context.runOnClient(client -> {
			Composition composition = this.composer(client).composition();
			Glyph arrow = composition.library().glyph(FONT, 0xE003);
			composition.add(Piece.glyph(arrow, Style.EMPTY, 60, 0));
			composition.add(Piece.glyph(arrow, Style.EMPTY, 10, 2));
			composition.frame(120);
			Piece backdrop = Piece.stretch(composition.library().glyph(FONT, 0xE001), Style.EMPTY, 0, 3);
			backdrop.span(120);
			composition.add(backdrop);
			composition.back(backdrop);
			composition.add(Piece.text("Back row", Style.EMPTY, 4, 3));
			Piece chip = Piece.stretch(composition.library().glyph(FONT, 0xE001), Style.EMPTY, 0, 4);
			chip.capLeft(composition.library().glyph(FONT, 0xE000));
			chip.capRight(composition.library().glyph(FONT, 0xE002));
			chip.label(Text.literal("NEW"));
			composition.add(chip);
			composition.anchor(chip, Anchor.RIGHT);
			chip.offset(0);
			chip.label(Text.literal("UPDATED"));
			composition.changed();
			int[] box = GlyphComposeUtil.bounds(chip, composition.library());
			if (box[0] + box[2] != 120) {
				throw new AssertionError("The right-anchored chip ends at " + (box[0] + box[2]) + " instead of the frame edge");
			}
		});
		double[] status = context.computeOnClient(client -> new double[] {30 * client.getWindow().getGuiScale(), (client.getWindow().getGuiScaledHeight() - 15) * client.getWindow().getGuiScale()});
		context.getInput().setCursorPos(status[0], status[1]);
		context.waitTicks(5);
		context.takeScreenshot("designer-composer");
		Composed composed = context.computeOnClient(client -> this.composer(client).composition().compose());
		if (composed.inexact() != 0) {
			throw new AssertionError(composed.inexact() + " gaps couldn't be spaced exactly");
		}
		int overshoots = context.computeOnClient(client -> GlyphComposeUtil.overshoots(composed.text(), this.composer(client).composition().library()));
		if (overshoots != 0) {
			throw new AssertionError(overshoots + " composed lines step back past the widest line");
		}
		context.runOnClient(client -> this.composer(client).apply());
		context.waitTicks(5);
		this.expectShown(context, "DesignerScreen", "applying the composer");
		context.takeScreenshot("designer-composed");
		Part message = context.computeOnClient(client -> this.first(this.designer(client).design(), PartKind.MESSAGE));
		if (message.integer("width") != composed.width() || !message.text("contents").equals(composed.text())) {
			throw new AssertionError("The composer didn't write back to the message");
		}
		if (message.string("layout").isEmpty()) {
			throw new AssertionError("The composer didn't save its layout");
		}
		context.runOnClient(client -> this.designer(client).compose(message, "contents"));
		context.waitTicks(10);
		this.expectShown(context, "GlyphComposerScreen", "reopening the composer");
		boolean kept = context.computeOnClient(client -> {
			Composition composition = this.composer(client).composition();
			return composition.frame() == 120 && composition.pieces().stream().filter(Piece::isStretch).count() == 2;
		});
		if (!kept) {
			throw new AssertionError("Reopening the composer lost the stretch pieces or the frame");
		}
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
		this.expectShown(context, "DesignerScreen", "closing the reopened composer");
		String json = context.computeOnClient(client -> ExportUtil.dialogJson(this.designer(client).design()));
		String error = context.computeOnClient(client -> kernel.platform().client().dialogs().open(json, events::add));
		if (error != null) {
			throw new AssertionError("The game rejected the composed dialog: " + error + "\n" + json);
		}
		context.waitTicks(10);
		this.expectDialog(context, "testing the composed dialog");
		context.takeScreenshot("designer-composed-dialog");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
	}

	private void templates(ClientGameTestContext context, Kernel kernel, List<DialogPreviewEvent> events) {
		context.setScreen(() -> null);
		context.waitTicks(2);
		context.runOnClient(client -> kernel.platform().client().commands().send("designer"));
		context.waitTicks(10);
		this.expectShown(context, "DesignerScreen", "reopening /designer");
		context.runOnClient(client -> {
			DesignerScreen designer = this.designer(client);
			designer.replace(this.templateDesign());
			designer.select(designer.design().data());
		});
		context.waitTicks(5);
		context.takeScreenshot("designer-template");
		List<String> labels = context.computeOnClient(client -> this.designer(client).rendered().design().parts(PartGroup.BUTTON).stream().map(part -> part.text("label").plain()).toList());
		if (!labels.equals(List.of("Find a cave", "Bake bread"))) {
			throw new AssertionError("The template rendered buttons " + labels);
		}
		Part message = context.computeOnClient(client -> this.first(this.designer(client).design(), PartKind.MESSAGE));
		context.runOnClient(client -> this.designer(client).compose(message, "contents"));
		context.waitTicks(10);
		this.expectShown(context, "GlyphComposerScreen", "composing a template message");
		context.runOnClient(client -> {
			Composition composition = this.composer(client).composition();
			Piece line = composition.add(Piece.text("{index}. {quest.name}, {quest.reward}", Style.EMPTY, 0, 1));
			Section section = composition.addSection(1, 1);
			section.repeat("quests");
			section.as("quest");
			composition.select(line);
		});
		context.waitTicks(5);
		context.takeScreenshot("designer-template-composer");
		context.runOnClient(client -> this.composer(client).apply());
		context.waitTicks(5);
		this.expectShown(context, "DesignerScreen", "applying the template composer");
		String plain = context.computeOnClient(client -> this.first(this.designer(client).rendered().design(), PartKind.MESSAGE).text("contents").plain());
		if (!plain.contains("Quests for Alex") || !plain.contains("1. Gather wood, 5 coins") || !plain.contains("3. Bake bread, 3 coins")) {
			throw new AssertionError("The template message rendered as:\n" + plain);
		}
		String raw = context.computeOnClient(client -> this.first(this.designer(client).design(), PartKind.MESSAGE).text("contents").plain());
		if (!raw.contains("{quest.name}")) {
			throw new AssertionError("Applying the composer filled in the template itself:\n" + raw);
		}
		context.takeScreenshot("designer-template-preview");
		String json = context.computeOnClient(client -> ExportUtil.dialogJson(this.designer(client).rendered().design()));
		String error = context.computeOnClient(client -> kernel.platform().client().dialogs().open(json, events::add));
		if (error != null) {
			throw new AssertionError("The game rejected the template dialog: " + error + "\n" + json);
		}
		context.waitTicks(10);
		this.expectDialog(context, "testing the template dialog");
		context.takeScreenshot("designer-template-dialog");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
	}

	private Design templateDesign() {
		Design design = Design.of();
		design.name("custom:quests");
		design.edition(Edition.JAVA);
		design.dialog().set("type", "multi_action").set("title", Text.literal("{player}'s quests"));
		design.dialogParts().clear();
		design.dialogParts().add(new Part(PartKind.MESSAGE).set("contents", Text.literal("Quests for {player}")));
		design.dialogParts().add(new Part(PartKind.MESSAGE).set("contents", Text.literal("All done, well played!")).set("show_if", "open == 0"));
		design.dialogParts().add(new Part(PartKind.BUTTON).set("label", Text.literal("{quest.name}")).set("value", "say {quest.name}")
			.set("repeat", "quests").set("as", "quest").set("show_if", "!quest.done"));
		design.data().set("enabled", true).set("json", "{\"player\":\"Alex\",\"open\":2,\"quests\":["
			+ "{\"name\":\"Gather wood\",\"reward\":\"5 coins\",\"done\":true},"
			+ "{\"name\":\"Find a cave\",\"reward\":\"10 coins\",\"done\":false},"
			+ "{\"name\":\"Bake bread\",\"reward\":\"3 coins\",\"done\":false}]}");
		return design;
	}

	private Part first(Design design, PartKind kind) {
		return design.dialogParts().stream().filter(part -> part.kind() == kind).findFirst().orElseThrow(() -> new AssertionError("No " + kind + " part"));
	}

	private GlyphComposerScreen composer(Minecraft client) {
		return (GlyphComposerScreen) ((HostScreen) this.screen(client)).ui();
	}

	private void click(ClientGameTestContext context, String label) {
		double[] point = context.computeOnClient(client -> {
				Screen screen = this.screen(client);
				AbstractWidget widget = this.find(screen.children(), label);
				if (widget == null) {
					throw new AssertionError("No '" + label + "' widget on " + screen.getClass().getSimpleName());
				}
				double scale = client.getWindow().getGuiScale();
				return new double[] {(widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale};
			});
		context.getInput().setCursorPos(point[0], point[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(10);
	}

	private void expectDialog(ClientGameTestContext context, String what) {
		String shown = context.computeOnClient(client -> this.screen(client) == null ? null : this.screen(client).getClass().getSimpleName());
		if (shown == null || !shown.contains("Dialog")) {
			throw new AssertionError(what + " left " + shown + " open");
		}
	}

	private Design javaDesign() {
		Design design = Design.of();
		design.name("custom:welcome");
		design.edition(Edition.JAVA);
		design.dialog().set("type", "multi_action").set("title", Text.literal("Welcome to the server"));
		design.dialogParts().clear();
		design.dialogParts().add(new Part(PartKind.MESSAGE).set("contents", LegacyTextUtil.parse("§6Pick what you want to do. §7Nothing here talks to a server.")));
		design.dialogParts().add(new Part(PartKind.ITEM).set("description", Text.literal("A shiny diamond")));
		design.dialogParts().add(new Part(PartKind.TEXT_INPUT));
		design.dialogParts().add(new Part(PartKind.BOOLEAN_INPUT).set("initial", true));
		design.dialogParts().add(new Part(PartKind.OPTION_INPUT).set("initial", "green"));
		design.dialogParts().add(new Part(PartKind.RANGE_INPUT).set("initial", "4"));
		design.dialogParts().add(new Part(PartKind.BUTTON).set("label", Text.literal(SAY)).set("value", "say hi"));
		design.dialogParts().add(new Part(PartKind.BUTTON).set("label", Text.literal("Open the wiki")).set("action", "open_url").set("value", "https://minecraft.wiki"));
		design.dialogParts().add(new Part(PartKind.BUTTON).set("label", Text.literal("Copy the IP")).set("action", "copy_to_clipboard").set("value", "play.example.net"));
		return design;
	}

	private Design clickDesign() {
		Design design = Design.of();
		design.edition(Edition.JAVA);
		design.dialog().set("type", "multi_action").set("title", Text.literal("Click test")).set("after_action", "none").set("pause", false);
		design.dialogParts().clear();
		design.dialogParts().add(new Part(PartKind.MESSAGE).set("contents", Text.literal(LINK, Style.EMPTY.withClickEvent(new ClickEvent(ClickAction.RUN_COMMAND, "/say text")))));
		design.dialogParts().add(new Part(PartKind.MESSAGE).set("contents", Text.literal(CUSTOM, Style.EMPTY.withClickEvent(new ClickEvent(ClickAction.CUSTOM, "designer:test")))));
		design.dialogParts().add(new Part(PartKind.BUTTON).set("label", Text.literal(SAY)).set("value", "say hi"));
		return design;
	}

	private AbstractWidget find(List<? extends GuiEventListener> children, String label) {
		for (GuiEventListener child : children) {
			if (child instanceof AbstractWidget && label.equals(((AbstractWidget) child).getMessage().getString())) {
				return (AbstractWidget) child;
			}
			if (child instanceof ContainerEventHandler) {
				AbstractWidget found = this.find(((ContainerEventHandler) child).children(), label);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	private Design formDesign(String type) {
		Design design = Design.of();
		design.edition(Edition.BEDROCK);
		design.form().set("type", type).set("title", "§lServer menu").set("content", "Choose where to go");
		design.formParts().clear();
		if ("form".equals(type)) {
			design.formParts().add(new Part(PartKind.FORM_BUTTON).set("text", "§2Survival"));
			design.formParts().add(new Part(PartKind.FORM_BUTTON).set("text", "Creative").set("image_type", "url").set("image", "https://example.net/creative.png"));
			design.formParts().add(new Part(PartKind.FORM_BUTTON).set("text", "Minigames").set("image_type", "path"));
			return design;
		}
		design.formParts().add(new Part(PartKind.LABEL).set("text", "Fill in your §bsettings§r below."));
		design.formParts().add(new Part(PartKind.INPUT));
		design.formParts().add(new Part(PartKind.TOGGLE).set("default", true));
		design.formParts().add(new Part(PartKind.DROPDOWN).set("default", 1));
		design.formParts().add(new Part(PartKind.SLIDER).set("default", 3.0));
		design.formParts().add(new Part(PartKind.STEP_SLIDER).set("default", 2));
		return design;
	}

	private DesignerScreen designer(Minecraft client) {
		return (DesignerScreen) ((HostScreen) this.screen(client)).ui();
	}

	private void expectShown(ClientGameTestContext context, String name, String what) {
		String shown = context.computeOnClient(client -> {
			Screen screen = this.screen(client);
			return screen instanceof HostScreen ? ((HostScreen) screen).ui().getClass().getSimpleName() : screen == null ? null : screen.getClass().getSimpleName();
		});
		if (!name.equals(shown)) {
			throw new AssertionError(what + " opened " + shown);
		}
	}

	private Screen screen(Minecraft client) {
		//? if >=26.2 {
		return client.gui.screen();
		//?} else
		//return client.screen;
	}
}
