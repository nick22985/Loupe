package com.nick22985.lib.fabric.net;

import com.nick22985.lib.platform.PacketMessage;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public record PacketWatch(Predicate<String> detail, Consumer<PacketMessage> watcher) {
}
