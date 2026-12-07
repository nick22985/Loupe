package com.nick22985.lib.fabric.net;

//? if >=1.20.5 {
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public record RawPayload(CustomPacketPayload.Type<RawPayload> type, byte[] data) implements CustomPacketPayload {
}
//?}
