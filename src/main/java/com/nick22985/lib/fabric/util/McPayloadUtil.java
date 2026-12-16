package com.nick22985.lib.fabric.util;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
//? if >=1.20.5 {
import com.nick22985.lib.fabric.net.RawPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.RegistryFriendlyByteBuf;
//?}
//? if >=1.20.2 {
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.DiscardedPayload;
//?}

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class McPayloadUtil {
	private McPayloadUtil() {
	}

	public static Object payload(Packet<?> packet) {
		//? if >=1.20.2 {
		if (packet instanceof ClientboundCustomPayloadPacket custom) {
			return custom.payload();
		}
		if (packet instanceof ServerboundCustomPayloadPacket custom) {
			return custom.payload();
		}
		return null;
		//?} else
		//return packet instanceof ClientboundCustomPayloadPacket || packet instanceof ServerboundCustomPayloadPacket ? packet : null;
	}

	public static String channel(Object payload) {
		//? if >=1.20.5 {
		return ((CustomPacketPayload) payload).type().id().toString();
		//?} else if >=1.20.2 {
		/*return ((CustomPacketPayload) payload).id().toString();
		*///?} else {
		/*FriendlyByteBuf data = McPayloadUtil.data(payload);
		int index = data.readerIndex();
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		((Packet<?>) payload).write(buf);
		data.readerIndex(index);
		return buf.readIdentifier().toString();
		*///?}
	}

	public static byte[] data(Packet<?> packet, Object payload) {
		//? if >=1.20.5 {
		if (payload instanceof RawPayload raw) {
			return raw.data();
		}
		if (payload instanceof DiscardedPayload) {
			return null;
		}
		try {
			FriendlyByteBuf buf = McPayloadUtil.buffer();
			if (packet instanceof ClientboundCustomPayloadPacket custom) {
				if (buf instanceof RegistryFriendlyByteBuf registry) {
					ClientboundCustomPayloadPacket.GAMEPLAY_STREAM_CODEC.encode(registry, custom);
				} else {
					ClientboundCustomPayloadPacket.CONFIG_STREAM_CODEC.encode(buf, custom);
				}
			} else {
				ServerboundCustomPayloadPacket.STREAM_CODEC.encode(buf, (ServerboundCustomPayloadPacket) packet);
			}
			buf.readUtf();
			return McPayloadUtil.remaining(buf);
		} catch (RuntimeException e) {
			return null;
		}
		//?} else if >=1.20.2 {
		/*if (payload instanceof DiscardedPayload) {
			return null;
		}
		try {
			FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
			((CustomPacketPayload) payload).write(buf);
			return McPayloadUtil.remaining(buf);
		} catch (RuntimeException e) {
			return null;
		}
		*///?} else {
		/*FriendlyByteBuf buf = McPayloadUtil.data(payload);
		byte[] data = new byte[buf.readableBytes()];
		buf.getBytes(buf.readerIndex(), data);
		return data;
		*///?}
	}

	private static byte[] remaining(FriendlyByteBuf buf) {
		byte[] data = new byte[buf.readableBytes()];
		buf.readBytes(data);
		return data;
	}

	//? if <1.20.2 {
	/*private static FriendlyByteBuf data(Object payload) {
		return payload instanceof ClientboundCustomPayloadPacket custom ? custom.getData() : ((ServerboundCustomPayloadPacket) payload).getData();
	}
	*///?}

	//? if >=1.20.5 {
	private static FriendlyByteBuf buffer() {
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		return connection == null ? new FriendlyByteBuf(Unpooled.buffer()) : new RegistryFriendlyByteBuf(Unpooled.buffer(), connection.registryAccess());
	}
	//?}
}
