package com.nick22985.forensics.api.source;

import com.nick22985.forensics.api.BlockId;
import java.time.ZoneId;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record ParserContext(Supplier<ZoneId> zone, Function<String, BlockId> blocks, Supplier<String> world) {
}
