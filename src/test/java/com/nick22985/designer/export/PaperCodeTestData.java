package com.nick22985.designer.export;

import com.nick22985.designer.glyph.Anchor;
import com.nick22985.designer.glyph.FontStub;
import com.nick22985.designer.glyph.Glyph;
import com.nick22985.designer.glyph.GlyphComposeUtil;
import com.nick22985.designer.glyph.GlyphLibrary;
import com.nick22985.designer.glyph.LayoutJsonUtil;
import com.nick22985.designer.glyph.Piece;
import com.nick22985.designer.glyph.Section;
import com.nick22985.designer.glyph.WidthStub;
import com.nick22985.designer.model.Design;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.model.PartKind;
import com.nick22985.lib.text.ClickAction;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.HoverEvent;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
final class PaperCodeTestData {
	static final String QUESTS = "{\"player\":\"Alex\",\"coins\":120,\"guild\":null,\"quests\":[{\"id\":\"wood\",\"name\":\"Gather wood\",\"reward\":5,\"done\":true},{\"id\":\"cave\",\"name\":\"Find a cave\",\"reward\":10.5,\"done\":false}]}";
	static final String NEWS = "{\"title\":\"News\",\"posts\":[{\"name\":\"Patch\",\"body\":\"one two three four five six\",\"fresh\":true},{\"name\":\"Event\",\"body\":\"short\",\"fresh\":false}]}";
	private static final String SPACES = "{\"providers\":[{\"type\":\"space\",\"advances\":{\"\\uf801\":1,\"\\uf802\":2,\"\\uf803\":4,\"\\uf804\":8,\"\\uf805\":16,\"\\uf806\":32,\"\\uf807\":64,\"\\uf811\":-1,\"\\uf812\":-2,\"\\uf813\":-4,\"\\uf814\":-8,\"\\uf815\":-16,\"\\uf816\":-32,\"\\uf817\":-64}}]}";
	private static final String ICONS = "{\"providers\":[{\"type\":\"reference\",\"id\":\"demo:space\"},{\"type\":\"bitmap\",\"file\":\"demo:font/icons.png\",\"ascent\":7,\"height\":8,\"chars\":[\"\\ue000\\ue001\\ue002\\ue003\"]}]}";

	private PaperCodeTestData() {
	}

	static GlyphLibrary library() {
		return GlyphLibrary.load(new FontStub(Map.of(
			"demo:font/space.json", List.of(SPACES),
			"demo:font/icons.json", List.of(ICONS)
		)), new WidthStub());
	}

	static Design quests() {
		Design design = new Design();
		design.name("demo:quests");
		design.dialog().set("type", "multi_action").set("title", Text.literal("{player}'s quests", Style.EMPTY.withColor(Formatting.GOLD).withBold(true)))
			.set("pause", false).set("after_action", "wait_for_response").set("columns", 1);
		design.add(new Part(PartKind.MESSAGE).set("contents", Text.literal("Hi {player|friend}, you have ").append(Text.literal("{coins} coins", Style.EMPTY.withColor(0x55FF55)))));
		design.add(new Part(PartKind.MESSAGE).set("contents", Text.literal("Nothing to do").withStyle(Style.EMPTY.withItalic(true))).set("show_if", "quests.size == 0"));
		design.add(new Part(PartKind.ITEM).set("item", "minecraft:diamond").set("count", 3).set("components", "{custom_name:'\"Prize\"'}").set("description", Text.literal("Top prize")).set("show_tooltip", false));
		design.add(new Part(PartKind.TEXT_INPUT).set("key", "note").set("label", Text.literal("Note")).set("initial", "{player}").set("multiline", true).set("max_lines", 3));
		design.add(new Part(PartKind.BOOLEAN_INPUT).set("key", "notify").set("label", Text.literal("Notify me")).set("initial", true));
		design.add(new Part(PartKind.OPTION_INPUT).set("key", "difficulty").set("label", Text.literal("Difficulty")).set("options", "easy=Easy\nhard=&cHard").set("initial", "hard"));
		design.add(new Part(PartKind.RANGE_INPUT).set("key", "amount").set("label", Text.literal("Amount")).set("start", 1.0).set("end", 64.0).set("initial", "{coins}"));
		design.add(new Part(PartKind.BUTTON).set("label", Text.literal("{index}. {quest.name}", Style.EMPTY.withHoverEvent(HoverEvent.showText(Text.literal("Reward: {quest.reward}")))))
			.set("value", "quest start {quest.id}").set("repeat", "quests").set("as", "quest").set("show_if", "!quest.done && coins >= 100"));
		design.add(new Part(PartKind.BUTTON).set("label", Text.literal("Claim")).set("action", "dynamic/custom").set("value", "demo:claim").set("payload", "{\"player\":\"{player}\"}").set("width", 100));
		design.add(new Part(PartKind.BUTTON).set("label", Text.literal("Guild")).set("action", "custom").set("value", "demo:guild").set("payload", "{\"name\":\"{guild|none}\"}").set("show_if", "guild"));
		design.add(new Part(PartKind.BUTTON).set("label", Text.literal("Rules", Style.EMPTY.withClickEvent(new ClickEvent(ClickAction.OPEN_URL, "https://example.com/rules")))).set("action", "show_dialog").set("value", "demo:rules"));
		design.exit().set("label", Text.translatable("gui.back"));
		design.data().set("enabled", true).set("json", QUESTS);
		return design;
	}

	static Design news(GlyphLibrary library) {
		Glyph bar = library.glyph("demo:icons", 0xE000);
		Glyph dot = library.glyph("demo:icons", 0xE001);
		List<Piece> pieces = new ArrayList<>();
		pieces.add(Piece.text("{title}", Style.EMPTY, 0, 0));
		Piece edge = Piece.glyph(bar, Style.EMPTY, 0, 1);
		edge.extend(true);
		pieces.add(edge);
		pieces.add(Piece.text("{post.name}", Style.EMPTY, 12, 1));
		Piece fresh = Piece.glyph(dot, Style.EMPTY, 0, 1);
		fresh.anchor(Anchor.RIGHT);
		fresh.offset(-10);
		fresh.showIf("post.fresh");
		pieces.add(fresh);
		Piece body = Piece.text("{post.body}", Style.EMPTY, 12, 2);
		body.wrap(60);
		pieces.add(body);
		Piece side = Piece.glyph(bar, Style.EMPTY, 0, 2);
		side.extend(true);
		pieces.add(side);
		Piece chip = Piece.stretch(library.glyph("demo:icons", 0xE002), Style.EMPTY.withClickEvent(new ClickEvent(ClickAction.RUN_COMMAND, "/news {title}")), 0, 3);
		chip.capLeft(library.glyph("demo:icons", 0xE003));
		chip.label(Text.literal("Read {title}"));
		chip.anchor(Anchor.CENTER);
		pieces.add(chip);
		Section section = new Section(1, 2);
		section.repeat("posts");
		section.as("post");
		Design design = new Design();
		design.name("demo:news/board");
		design.dialog().set("type", "notice").set("title", Text.literal("{title}"));
		design.add(new Part(PartKind.MESSAGE).set("contents", GlyphComposeUtil.write(pieces, library, 120).text())
			.set("layout", LayoutJsonUtil.write(pieces, 120, List.of(section))));
		design.data().set("enabled", true).set("json", NEWS);
		return design;
	}

	static Design plain() {
		Design design = new Design();
		design.name("demo:welcome");
		design.dialog().set("type", "confirmation").set("title", Text.literal("Welcome"));
		design.add(new Part(PartKind.MESSAGE).set("contents", Text.literal("Read the {rules} first")).set("width", 250));
		design.add(new Part(PartKind.BUTTON).set("label", Text.literal("Accept")).set("value", "accept"));
		return design;
	}
}
