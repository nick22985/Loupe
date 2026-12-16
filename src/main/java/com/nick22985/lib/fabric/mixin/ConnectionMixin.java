package com.nick22985.lib.fabric.mixin;

import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.util.McPacketUtil;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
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

	@Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"))
	private void nick22985lib$received(ChannelHandlerContext context, Packet<?> packet, CallbackInfo info) {
		if (this.getReceiving() == PacketFlow.CLIENTBOUND) {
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
			LibRuntime.INSTANCE.tap().packet(packet, false);
		}
	}
}
