package com.nick22985.lib.fabric.util;

import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Block;
//? if >=1.18 {
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
//?}

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class McViewUtil {
	private McViewUtil() {
	}

	public static void reloadBlocks(Set<Block> blocks) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.level == null || mc.player == null || blocks.isEmpty()) {
			return;
		}
		//? if >=1.18 {
		ClientLevel level = mc.level;
		int radius = mc.options.getEffectiveRenderDistance() + 1;
		int centreX = mc.player.getBlockX() >> 4;
		int centreZ = mc.player.getBlockZ() >> 4;
		for (int x = centreX - radius; x <= centreX + radius; x++) {
			for (int z = centreZ - radius; z <= centreZ + radius; z++) {
				LevelChunk chunk = level.getChunkSource().getChunk(x, z, false);
				if (chunk == null) {
					continue;
				}
				LevelChunkSection[] sections = chunk.getSections();
				for (int i = 0; i < sections.length; i++) {
					if (!sections[i].hasOnlyAir() && sections[i].maybeHas(state -> blocks.contains(state.getBlock()))) {
						dirty(mc, x, level.getSectionYFromSectionIndex(i), z);
					}
				}
			}
		}
		//?} else
		//mc.levelRenderer.allChanged();
	}

	private static void dirty(Minecraft mc, int x, int y, int z) {
		//? if >=26.1 {
		mc.level.setSectionDirtyWithNeighbors(x, y, z);
		//?} else
		//mc.levelRenderer.setSectionDirtyWithNeighbors(x, y, z);
	}
}
