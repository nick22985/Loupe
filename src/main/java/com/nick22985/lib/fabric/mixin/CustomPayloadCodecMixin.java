package com.nick22985.lib.fabric.mixin;

//? if >=1.20.5 {
import com.nick22985.lib.fabric.LibRuntime;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
@Mixin(targets = "net.minecraft.network.protocol.common.custom.CustomPacketPayload$1")
public abstract class CustomPayloadCodecMixin {
	@Inject(method = "decode(Lnet/minecraft/network/FriendlyByteBuf;)Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;", at = @At("HEAD"))
	private void nick22985lib$decoding(FriendlyByteBuf buf, CallbackInfoReturnable<CustomPacketPayload> info) {
		LibRuntime.INSTANCE.tap().decoding(buf);
	}

	@Inject(method = "decode(Lnet/minecraft/network/FriendlyByteBuf;)Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;", at = @At("RETURN"))
	private void nick22985lib$decoded(FriendlyByteBuf buf, CallbackInfoReturnable<CustomPacketPayload> info) {
		LibRuntime.INSTANCE.tap().decoded(buf, info.getReturnValue(), true);
	}
}
//?}
