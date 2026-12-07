package com.nick22985.packtools;

import java.util.Map;
import java.util.Set;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record PackContext(Set<String> refs, Map<String, String> above) {
	public static final PackContext EMPTY = new PackContext(Set.of(), Map.of());
}
