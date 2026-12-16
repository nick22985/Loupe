package com.nick22985.lib.platform;

import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public interface PacketService {
	void watch(Predicate<String> detail, Consumer<PacketMessage> watcher);

	void watchConnections(Consumer<ConnectionEvent> watcher);
}
