package com.nick22985.forensics.api;

import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record SessionDiff(List<Edit> onlyOlder, List<Edit> onlyNewer, int shared, Map<String, Integer> newerByPlayer, Map<String, Integer> olderByPlayer) {
}
