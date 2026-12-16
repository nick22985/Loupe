package com.nick22985.forensics.api.source;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.EditItem;
import com.nick22985.forensics.api.util.ItemUtil;
import com.nick22985.lib.hook.ChatKind;
import com.nick22985.lib.text.HoverEvent;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * @author nick22985 Created on 12/13/26 for NBT-Editor
 */
class ItemHoverTest {
	private static final String TOOLTIP = "§b§oMYTHICAL FISHING BOOTS§7\n§7Lure III\n§5§oCaught off the deep end\n§7ID: §f#42";

	@Test
	void readsTheCustomNameFromTheItemHover() throws Exception {
		List<Edit> edits = parse(line("netherite_boots", TOOLTIP));
		assertEquals(1, edits.size());
		EditItem item = edits.get(0).item();
		assertEquals("MYTHICAL FISHING BOOTS", item.name());
		assertEquals(List.of("Lure III", "Caught off the deep end", "ID: #42"), item.lines());
		assertEquals("x1", edits.get(0).extra());
	}

	@Test
	void findsTracedItemsInAContainer() throws Exception {
		Edit boots = parse(line("netherite_boots", TOOLTIP)).get(0);
		Edit axe = parse(line("stone_axe", "")).get(0);
		List<Edit> traced = List.of(boots, axe);
		assertEquals(boots, ItemUtil.traced(traced, "minecraft:netherite_boots", () -> List.of(Text.literal("MYTHICAL FISHING BOOTS"), Text.literal("Lure III"), Text.literal("ID: #42"))));
		assertNull(ItemUtil.traced(traced, "minecraft:netherite_boots", () -> List.of(Text.literal("MYTHICAL FISHING BOOTS"), Text.literal("ID: #77"))));
		assertEquals(axe, ItemUtil.traced(traced, "minecraft:stone_axe", () -> {
			throw new AssertionError("A plain item shouldn't need its tooltip");
		}));
		assertNull(ItemUtil.traced(traced, "minecraft:diamond", List::of));
	}

	@Test
	void skipsPlainItemsAndTheTimeHover() throws Exception {
		assertNull(parse(line("paper", "")).get(0).item());
		EditItem enchanted = parse(line("netherite_boots", "§b§oNetherite Boots§7\n§7Protection IV")).get(0).item();
		assertNull(enchanted.name());
		assertEquals(List.of("Protection IV"), enchanted.lines());
	}

	@Test
	void matchesNamesAndLines() {
		EditItem item = ItemUtil.parse(TOOLTIP, null);
		assertEquals(true, item.matches("mythical"));
		assertEquals(true, item.matches("#42"));
		assertEquals(false, item.matches("sword"));
	}

	@Test
	void anIdKeyMatchesOnlyThatId() {
		EditItem item = ItemUtil.parse(TOOLTIP, null);
		assertEquals("ID: #42", ItemUtil.key(item));
		assertEquals(true, item.matches("ID: #42"));
		assertEquals(false, item.matches("ID: #4"));
		assertEquals("Plain", ItemUtil.key(new EditItem("Plain", List.of())));
	}

	@Test
	void tracesByIdAndUuidBeforeTheName() throws Exception {
		String uuid = "3f2a9c1e-7b44-4d2a-9e61-0c5b8d7a1f30";
		Edit both = parse(line("netherite_sword", "§bSVA§7\n§7ID: §f#9\n§8UUID: " + uuid)).get(0);
		Edit named = parse(line("netherite_helmet", "§bVALHALLA HELMET§7\n§7Unbreaking III")).get(0);
		List<Edit> traced = List.of(both, named);
		assertEquals("ID: #9 UUID: " + uuid, ItemUtil.key(both.item()));
		assertEquals(both, ItemUtil.traced(traced, "minecraft:netherite_sword", () -> List.of(Text.literal("Renamed"), Text.literal("§7ID: #9"), Text.literal("  UUID: " + uuid.toUpperCase(java.util.Locale.ROOT) + "  "))));
		assertNull(ItemUtil.traced(traced, "minecraft:netherite_sword", () -> List.of(Text.literal("SVA"), Text.literal("ID: #9"), Text.literal("UUID: 00000000-0000-0000-0000-000000000000"))));
		assertNull(ItemUtil.traced(traced, "minecraft:netherite_sword", () -> List.of(Text.literal("SVA"), Text.literal("ID: #10"), Text.literal("UUID: " + uuid))));
		assertEquals(both, ItemUtil.traced(traced, "minecraft:netherite_sword", () -> List.of(Text.literal("SVA"), Text.literal("ID: #9"))));
		assertNull(ItemUtil.traced(traced, "minecraft:netherite_sword", () -> List.of(Text.literal("SVA"))));
		assertEquals(named, ItemUtil.traced(traced, "minecraft:netherite_helmet", () -> List.of(Text.literal("§b§oValhalla Helmet ✦"))));
		assertEquals(true, both.item().matches(ItemUtil.key(both.item())));
		assertEquals(" #9", ItemUtil.tag(both.item()));
		assertEquals(" 3f2a9c1e", ItemUtil.tag(new EditItem("SVA", List.of(uuid))));
	}

	private static Text line(String block, String tooltip) {
		Style time = Style.EMPTY.withHoverEvent(HoverEvent.showText(Text.literal("12/13/26 07:04")));
		Style item = tooltip.isEmpty() ? Style.EMPTY : Style.EMPTY.withHoverEvent(HoverEvent.showText(Text.literal(tooltip)));
		return Text.join(List.of(Text.literal("1.00/h ago", time), Text.literal(" - summ_r removed x1 "), Text.literal(block, item), Text.literal(".")));
	}

	private static List<Edit> parse(Text first) throws Exception {
		PatternPack pack = PatternPack.fromResource(PatternPack.FOLDER + "coreprotect.json");
		LogParser parser = new PackParser(pack, TranscriptTest.context());
		Instant now = Instant.parse("2026-12-13T08:00:00Z");
		List<Edit> out = new ArrayList<>();
		for (Text text : List.of(first, Text.literal("                 ^ (x5138/y133/z-1394/earth) (a:container)"))) {
			for (ParseResult result : parser.accept(ChatLine.of(text, ChatKind.SYSTEM, now))) {
				if (result instanceof EditFound found) {
					out.add(found.edit());
				}
			}
		}
		return out;
	}
}
