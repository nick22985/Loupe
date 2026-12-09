package com.nick22985.lib.fabric.mixin;

//? if <26.1 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.nick22985.lib.fabric.client.RawDayTime;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/^*
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 ^/
@Mixin(ClientLevel.class)
public abstract class ClientLevelTimeMixin {
	@Shadow
	@Final
	private ClientLevel.ClientLevelData clientLevelData;

	//? if >=1.21.3 {
	@ModifyExpressionValue(method = "tickTime", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel$ClientLevelData;getDayTime()J"))
	//?} else
	//@ModifyExpressionValue(method = "tickTime", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/WritableLevelData;getDayTime()J"))
	private long nick22985lib$rawDayTime(long dayTime) {
		return ((RawDayTime) this.clientLevelData).nick22985lib$rawDayTime();
	}
}
*///?}
