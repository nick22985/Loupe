package com.nick22985.forensics.api;

import java.util.Set;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record OreKind(String id, int priority, Set<String> blocks) {
}
