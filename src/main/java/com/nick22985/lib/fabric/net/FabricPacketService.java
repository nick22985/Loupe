package com.nick22985.lib.fabric.net;

import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.platform.ConnectionEvent;
import com.nick22985.lib.platform.PacketMessage;
import com.nick22985.lib.platform.PacketService;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class FabricPacketService implements PacketService {
	@Override
	public void watch(Predicate<String> detail, Consumer<PacketMessage> watcher) {
		LibRuntime.INSTANCE.tap().watch(new PacketWatch(detail, watcher));
	}

	@Override
	public void watchConnections(Consumer<ConnectionEvent> watcher) {
		LibRuntime.INSTANCE.connections().watch(watcher);
	}
}
