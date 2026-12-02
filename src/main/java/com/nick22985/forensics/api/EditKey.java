package com.nick22985.forensics.api;

import com.nick22985.lib.platform.BlockPos;
import java.time.Instant;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record EditKey(Instant time, String player, Action action, String block, BlockPos pos, String world) {
}
