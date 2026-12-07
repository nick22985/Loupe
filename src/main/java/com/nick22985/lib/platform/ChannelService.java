package com.nick22985.lib.platform;

import java.util.Set;
import java.util.function.Consumer;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public interface ChannelService {
	void listen(String channel, Consumer<byte[]> receiver);

	boolean canSend(String channel);

	void send(String channel, byte[] data);

	Set<String> serverChannels();

	Set<String> clientChannels();

	void watch(Consumer<ChannelMessage> watcher);
}
