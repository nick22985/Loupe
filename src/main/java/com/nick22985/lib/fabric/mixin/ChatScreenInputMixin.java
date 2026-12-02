package com.nick22985.lib.fabric.mixin;

import com.nick22985.lib.fabric.LibRuntime;
import net.minecraft.client.gui.screens.ChatScreen;
import org.apache.commons.lang3.StringUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
@Mixin(ChatScreen.class)
public abstract class ChatScreenInputMixin {
	@ModifyArg(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/EditBox;setMaxLength(I)V"), index = 0)
	private int nick22985lib$maxLength(int length) {
		return LibRuntime.INSTANCE.longChat() ? Integer.MAX_VALUE : length;
	}

	//? if >=1.19 {
	@Inject(method = "normalizeChatMessage", at = @At("HEAD"), cancellable = true)
	private void nick22985lib$normalize(String message, CallbackInfoReturnable<String> info) {
		String trimmed = message.trim();
		if (LibRuntime.INSTANCE.longChat() && LibRuntime.INSTANCE.clientCommand(trimmed)) {
			info.setReturnValue(StringUtils.normalizeSpace(trimmed));
		}
	}
	//?}
}
