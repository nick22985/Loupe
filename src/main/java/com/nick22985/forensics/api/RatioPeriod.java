package com.nick22985.forensics.api;

import java.time.Instant;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record RatioPeriod(Instant from, Instant to, List<Deposit> deposits) {
}
