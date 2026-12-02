package com.nick22985.lib.platform;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public record BlockHit(String dimension, BlockPos pos, String blockId, boolean hasBlockEntity) implements Hit {
}
