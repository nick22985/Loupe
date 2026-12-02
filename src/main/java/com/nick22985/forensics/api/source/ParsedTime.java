package com.nick22985.forensics.api.source;

import com.nick22985.forensics.api.TimePrecision;
import java.time.Instant;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record ParsedTime(Instant instant, TimePrecision precision) {
}
