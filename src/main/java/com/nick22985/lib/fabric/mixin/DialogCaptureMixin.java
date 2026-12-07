package com.nick22985.lib.fabric.mixin;

//? if >=1.21.6 {
import com.nick22985.lib.fabric.client.FabricDialogService;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogConnectionAccess;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.core.Holder;
import net.minecraft.server.dialog.Dialog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class DialogCaptureMixin {
	@Inject(method = "showDialog(Lnet/minecraft/core/Holder;Lnet/minecraft/client/gui/screens/dialog/DialogConnectionAccess;Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"))
	private void nick22985lib$capture(Holder<Dialog> dialog, DialogConnectionAccess access, Screen screen, CallbackInfo info) {
		FabricDialogService.capture(dialog.value());
	}
}
//?}
