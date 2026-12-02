package com.nick22985.forensics.api.source;

import com.nick22985.lib.platform.BlockPos;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record ContextCoords(BlockPos pos, String world, String rule) implements ParseResult {
}
