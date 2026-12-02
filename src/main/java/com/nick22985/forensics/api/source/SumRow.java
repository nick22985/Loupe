package com.nick22985.forensics.api.source;

import com.nick22985.forensics.api.BlockId;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record SumRow(BlockId block, int created, int destroyed, String rule) implements ParseResult {
}
