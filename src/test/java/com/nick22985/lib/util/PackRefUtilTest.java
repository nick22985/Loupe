package com.nick22985.lib.util;

import com.nick22985.lib.json.JsonException;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
class PackRefUtilTest {
	private static List<String> refs(String path, String json) throws JsonException {
		return PackRefUtil.refs(path, JsonUtil.parse(json, true));
	}

	@Test
	void readsModelParentsAndTextures() throws JsonException {
		assertEquals(List.of("demo:models/item/base.json", "minecraft:textures/item/stick.png", "demo:textures/item/gem.png", "demo:models/item/gem_lit.json"),
			refs("demo:models/item/gem.json", """
				{"parent": "demo:item/base", "textures": {"layer0": "item/stick", "layer1": "demo:item/gem", "particle": "#layer0"},
				 "overrides": [{"predicate": {"custom_model_data": 1}, "model": "demo:item/gem_lit"}]}"""));
		assertEquals(List.of(), refs("demo:models/item/flat.json", "{\"parent\": \"builtin/generated\"}"));
	}

	@Test
	void walksBlockStatesAndItemDefinitions() throws JsonException {
		assertEquals(List.of("demo:models/block/lamp_off.json", "demo:models/block/lamp_on.json", "demo:models/block/lamp_post.json"), refs("demo:blockstates/lamp.json", """
			{"variants": {"lit=false": {"model": "demo:block/lamp_off"}, "lit=true": [{"model": "demo:block/lamp_on", "y": 90}]},
			 "multipart": [{"apply": {"model": "demo:block/lamp_post"}}]}"""));
		assertEquals(List.of("demo:models/item/wand.json", "demo:models/item/wand_lit.json", "minecraft:models/item/chest.json"), refs("demo:items/wand.json", """
			{"model": {"type": "minecraft:condition", "on_true": {"type": "minecraft:model", "model": "demo:item/wand"},
			 "on_false": {"type": "minecraft:select", "cases": [{"when": "x", "model": {"type": "minecraft:model", "model": "demo:item/wand_lit"}}],
			 "fallback": {"type": "minecraft:special", "base": "item/chest", "model": {"type": "minecraft:chest", "texture": "normal"}}}}}"""));
	}

	@Test
	void readsFontsAtlasesSoundsAndEquipment() throws JsonException {
		assertEquals(List.of("demo:textures/font/icons.png", "demo:font/round.ttf", "minecraft:font/include/space.json"), refs("demo:font/default.json", """
			{"providers": [{"type": "bitmap", "file": "demo:font/icons.png", "chars": ["a"]}, {"type": "ttf", "file": "demo:round.ttf"},
			 {"type": "reference", "id": "minecraft:include/space"}, {"type": "space", "advances": {" ": 4}}]}"""));
		assertEquals(List.of("demo:textures/misc/glow.png", "demo:textures/gear/plate.png", "demo:textures/palettes/key.png", "demo:textures/palettes/red.png"),
			refs("minecraft:atlases/blocks.json", """
				{"sources": [{"type": "directory", "source": "block"}, {"type": "single", "resource": "demo:misc/glow"},
				 {"type": "paletted_permutations", "textures": ["demo:gear/plate"], "palette_key": "demo:palettes/key", "permutations": {"red": "demo:palettes/red"}}]}"""));
		assertEquals(List.of("minecraft:sounds/demo/hum.ogg", "demo:sounds/demo/buzz.ogg"), refs("demo:sounds.json", """
			{"hum": {"sounds": ["demo/hum", {"name": "demo:demo/buzz"}, {"name": "other.event", "type": "event"}]}}"""));
		assertEquals(List.of("demo:textures/entity/equipment/humanoid/ruby.png"), refs("demo:equipment/ruby.json", "{\"layers\": {\"humanoid\": [{\"texture\": \"demo:ruby\"}]}}"));
	}

	@Test
	void listsGeneratedSprites() throws JsonException {
		Set<String> generated = PackRefUtil.generated(JsonUtil.parse("""
			{"sources": [{"type": "paletted_permutations", "textures": ["demo:gear/plate"], "palette_key": "demo:palettes/key",
			 "permutations": {"red": "demo:palettes/red", "blue": "demo:palettes/blue"}}]}""", true));
		assertEquals(Set.of("demo:textures/gear/plate_red.png", "demo:textures/gear/plate_blue.png"), generated);
	}

	@Test
	void pointsAtTheLineAndColumnOfAnError() {
		String text = "{\n  \"a\": 1,\n  \"b\" 2\n}";
		JsonException error = assertThrows(JsonException.class, () -> JsonUtil.parse(text, true));
		assertTrue(PackRefUtil.error(text, error).startsWith("3:7:"), PackRefUtil.error(text, error));
	}

	@Test
	void checksResourcePaths() {
		assertTrue(PackRefUtil.validPath("textures/item/ruby_2.png"));
		assertFalse(PackRefUtil.validPath("textures/item/Ruby.png"));
		assertFalse(PackRefUtil.validPath("textures/item/ruby gem.png"));
		assertTrue(PackRefUtil.validNamespace("demo.pack-1"));
		assertFalse(PackRefUtil.validNamespace("Demo"));
	}
}
