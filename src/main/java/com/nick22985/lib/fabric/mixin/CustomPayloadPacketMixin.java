package com.nick22985.lib.fabric.mixin;

//? if >=1.20.2 && <1.20.5 {
/*import com.nick22985.lib.fabric.LibRuntime;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.DiscardedPayload;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/^*
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 ^/
@Mixin(ClientboundCustomPayloadPacket.class)
public abstract class CustomPayloadPacketMixin {
	@Inject(method = "readUnknownPayload", at = @At("HEAD"))
	private static void nick22985lib$decoding(Identifier id, FriendlyByteBuf buf, CallbackInfoReturnable<DiscardedPayload> info) {
		LibRuntime.INSTANCE.tap().decoding(buf);
	}

	@Inject(method = "readUnknownPayload", at = @At("RETURN"))
	private static void nick22985lib$decoded(Identifier id, FriendlyByteBuf buf, CallbackInfoReturnable<DiscardedPayload> info) {
		LibRuntime.INSTANCE.tap().decoded(buf, info.getReturnValue(), false);
	}
}
*///?}
