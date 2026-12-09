package com.nick22985.lib.fabric.mixin;

//? if <26.1 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.client.RawDayTime;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/^*
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 ^/
@Mixin(ClientLevel.ClientLevelData.class)
public abstract class ClientLevelDataTimeMixin implements RawDayTime {
	@Shadow
	private long dayTime;

	@ModifyReturnValue(method = "getDayTime", at = @At("RETURN"))
	private long nick22985lib$fixedTime(long ticks) {
		return LibRuntime.INSTANCE.view().dayTime(ticks);
	}

	@Override
	public long nick22985lib$rawDayTime() {
		return this.dayTime;
	}
}
*///?}
