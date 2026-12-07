package com.nick22985.lib.fabric.net;

import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.util.McIdUtil;
import com.nick22985.lib.platform.ChannelMessage;
import com.nick22985.lib.platform.ChannelService;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.resources.Identifier;
//? if >=1.20.5 {
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?} else {
/*import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;
*///?}

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class FabricChannelService implements ChannelService {
	//? if >=1.20.5 {
	private final Map<String, CustomPacketPayload.Type<RawPayload>> types = new HashMap<>();
	//?} else
	//private final Map<String, Identifier> types = new HashMap<>();

	@Override
	public void listen(String channel, Consumer<byte[]> receiver) {
		//? if >=1.20.5 {
		ClientPlayNetworking.registerGlobalReceiver(this.type(channel), (payload, context) -> receiver.accept(payload.data()));
		//?} else {
		/*ClientPlayNetworking.registerGlobalReceiver(this.type(channel), (client, handler, buf, sender) -> {
			byte[] data = this.read(buf);
			client.execute(() -> receiver.accept(data));
		});
		*///?}
	}

	@Override
	public boolean canSend(String channel) {
		return ClientPlayNetworking.canSend(this.type(channel));
	}

	@Override
	public void send(String channel, byte[] data) {
		//? if >=1.20.5 {
		ClientPlayNetworking.send(new RawPayload(this.type(channel), data));
		//?} else {
		/*FriendlyByteBuf buf = PacketByteBufs.create();
		buf.writeBytes(data);
		ClientPlayNetworking.send(this.type(channel), buf);
		*///?}
	}

	@Override
	public Set<String> serverChannels() {
		try {
			return this.names(ClientPlayNetworking.getSendable());
		} catch (IllegalStateException e) {
			return Set.of();
		}
	}

	@Override
	public Set<String> clientChannels() {
		try {
			return this.names(ClientPlayNetworking.getReceived());
		} catch (IllegalStateException e) {
			return this.names(ClientPlayNetworking.getGlobalReceivers());
		}
	}

	@Override
	public void watch(Consumer<ChannelMessage> watcher) {
		LibRuntime.INSTANCE.tap().watch(watcher);
	}

	private Set<String> names(Set<Identifier> ids) {
		Set<String> names = new TreeSet<>();
		for (Identifier id : ids) {
			names.add(id.toString());
		}
		return names;
	}

	private byte[] read(FriendlyByteBuf buf) {
		byte[] data = new byte[buf.readableBytes()];
		buf.readBytes(data);
		return data;
	}

	//? if >=1.20.5 {
	private synchronized CustomPacketPayload.Type<RawPayload> type(String channel) {
		return this.types.computeIfAbsent(channel, this::register);
	}

	private CustomPacketPayload.Type<RawPayload> register(String channel) {
		CustomPacketPayload.Type<RawPayload> type = new CustomPacketPayload.Type<>(McIdUtil.parse(channel));
		StreamCodec<FriendlyByteBuf, RawPayload> codec = StreamCodec.of((buf, payload) -> buf.writeBytes(payload.data()), buf -> new RawPayload(type, this.read(buf)));
		//? if >=26.1 {
		PayloadTypeRegistry.serverboundPlay().register(type, codec);
		PayloadTypeRegistry.clientboundPlay().register(type, codec);
		//?} else {
		/*PayloadTypeRegistry.playC2S().register(type, codec);
		PayloadTypeRegistry.playS2C().register(type, codec);
		*///?}
		return type;
	}
	//?} else {
	/*private synchronized Identifier type(String channel) {
		return this.types.computeIfAbsent(channel, McIdUtil::parse);
	}
	*///?}
}
