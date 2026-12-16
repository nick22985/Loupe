package com.nick22985.lib.fabric.mixin;

import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.util.McPacketUtil;
import io.netty.channel.ChannelHandlerContext;
import java.net.SocketAddress;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.21 {
import net.minecraft.network.DisconnectionDetails;
//?}
//? if >=1.21.6 {
import io.netty.channel.ChannelFutureListener;
//?} else if >=1.19 {
/*import net.minecraft.network.PacketSendListener;
*///?} else {
/*import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.GenericFutureListener;
*///?}

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
@Mixin(Connection.class)
public abstract class ConnectionMixin {
	@Shadow
	public abstract PacketFlow getReceiving();

	@Inject(method = "<init>", at = @At("RETURN"))
	private void nick22985lib$opened(CallbackInfo info) {
		if (this.getReceiving() == PacketFlow.CLIENTBOUND) {
			LibRuntime.INSTANCE.connections().opened((Connection) (Object) this);
		}
	}

	@Inject(method = "channelActive(Lio/netty/channel/ChannelHandlerContext;)V", at = @At("HEAD"))
	private void nick22985lib$connected(ChannelHandlerContext context, CallbackInfo info) {
		if (this.getReceiving() == PacketFlow.CLIENTBOUND) {
			SocketAddress address = context.channel().remoteAddress();
			LibRuntime.INSTANCE.connections().connected((Connection) (Object) this, address);
		}
	}

	@Inject(method = "channelInactive(Lio/netty/channel/ChannelHandlerContext;)V", at = @At("TAIL"))
	private void nick22985lib$closed(ChannelHandlerContext context, CallbackInfo info) {
		if (this.getReceiving() == PacketFlow.CLIENTBOUND) {
			LibRuntime.INSTANCE.connections().closed((Connection) (Object) this);
		}
	}

	@Inject(method = "exceptionCaught(Lio/netty/channel/ChannelHandlerContext;Ljava/lang/Throwable;)V", at = @At("HEAD"))
	private void nick22985lib$error(ChannelHandlerContext context, Throwable error, CallbackInfo info) {
		if (this.getReceiving() == PacketFlow.CLIENTBOUND) {
			LibRuntime.INSTANCE.connections().error((Connection) (Object) this, error);
		}
	}

	@Inject(method = "disconnect(Lnet/minecraft/network/chat/Component;)V", at = @At("HEAD"))
	private void nick22985lib$disconnect(Component reason, CallbackInfo info) {
		if (this.getReceiving() == PacketFlow.CLIENTBOUND) {
			LibRuntime.INSTANCE.connections().disconnect((Connection) (Object) this, reason);
		}
	}

	//? if >=1.21 {
	@Inject(method = "disconnect(Lnet/minecraft/network/DisconnectionDetails;)V", at = @At("HEAD"))
	private void nick22985lib$disconnectDetails(DisconnectionDetails details, CallbackInfo info) {
		if (this.getReceiving() == PacketFlow.CLIENTBOUND) {
			LibRuntime.INSTANCE.connections().disconnect((Connection) (Object) this, details.reason());
		}
	}
	//?}

	@Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"))
	private void nick22985lib$received(ChannelHandlerContext context, Packet<?> packet, CallbackInfo info) {
		if (this.getReceiving() == PacketFlow.CLIENTBOUND) {
			LibRuntime.INSTANCE.connections().received((Connection) (Object) this, packet);
			LibRuntime.INSTANCE.tap().packet(packet, true);
		}
	}

	//? if >=1.21.6 {
	@Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"), cancellable = true)
	private void nick22985lib$sent(Packet<?> packet, ChannelFutureListener listener, boolean flush, CallbackInfo info) {
	//?} else if >=1.20.2 {
	/*@Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;Z)V", at = @At("HEAD"), cancellable = true)
	private void nick22985lib$sent(Packet<?> packet, PacketSendListener listener, boolean flush, CallbackInfo info) {
	*///?} else if >=1.19 {
	/*@Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V", at = @At("HEAD"), cancellable = true)
	private void nick22985lib$sent(Packet<?> packet, PacketSendListener listener, CallbackInfo info) {
	*///?} else {
	/*@Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/util/concurrent/GenericFutureListener;)V", at = @At("HEAD"), cancellable = true)
	private void nick22985lib$sent(Packet<?> packet, GenericFutureListener<? extends Future<? super Void>> listener, CallbackInfo info) {
	*///?}
		if (this.getReceiving() == PacketFlow.CLIENTBOUND) {
			if (LibRuntime.INSTANCE.commandSent(McPacketUtil.unsignedCommand(packet))) {
				info.cancel();
				return;
			}
			LibRuntime.INSTANCE.connections().sent((Connection) (Object) this, packet);
			LibRuntime.INSTANCE.tap().packet(packet, false);
		}
	}
}
