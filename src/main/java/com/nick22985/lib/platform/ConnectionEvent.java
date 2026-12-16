package com.nick22985.lib.platform;

import java.util.List;

/**
 * @author nick22985 Created on 12/15/26 for NBT-Editor
 */
public record ConnectionEvent(long time, int connection, ConnectionStep step, String address, String detail, String thread, List<String> stack) {
}
