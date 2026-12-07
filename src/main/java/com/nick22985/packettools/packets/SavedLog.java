package com.nick22985.packettools.packets;

import com.nick22985.lib.platform.PacketMessage;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record SavedLog(String server, long saved, List<PacketMessage> messages, Map<String, PacketStats> stats) {
}
