package com.nick22985.forensics.api;

import com.nick22985.lib.platform.BlockPos;

/**
 * @author nick22985 Created on 12/13/26 for NBT-Editor
 */
public record ItemFlow(String player, BlockPos from, BlockPos to, int moves) {
}
