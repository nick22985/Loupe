package com.nick22985.lib.fabric.mixin;

//? if <1.19 {
/*import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.util.McChatUtil;
import java.util.UUID;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/^*
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 ^/
@Mixin(Gui.class)
public abstract class GuiChatMixin {
	@Inject(method = "handleChat", at = @At("HEAD"), cancellable = true)
	private void nick22985lib$handleChat(ChatType type, Component message, UUID sender, CallbackInfo info) {
		if (LibRuntime.INSTANCE.chatReceived(message, McChatUtil.kind(type), McChatUtil.sender(type, sender))) {
			info.cancel();
		}
	}
}
*///?}
