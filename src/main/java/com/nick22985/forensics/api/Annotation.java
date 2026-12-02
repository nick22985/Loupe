package com.nick22985.forensics.api;

import com.nick22985.lib.platform.BlockPos;
import java.time.Instant;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record Annotation(BlockPos pos, String world, Instant created, String text) {
}
