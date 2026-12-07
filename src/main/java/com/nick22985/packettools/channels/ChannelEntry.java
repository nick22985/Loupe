package com.nick22985.packettools.channels;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public record ChannelEntry(String channel, boolean server, boolean client, ChannelStats stats) {
}
