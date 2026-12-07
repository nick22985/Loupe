package com.nick22985.lib.fabric.mixin;

import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.server.packs.resources.ProfiledReloadInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
@Mixin(ProfiledReloadInstance.State.class)
public interface ProfiledStateAccessor {
	@Accessor("name")
	String nick22985lib$name();

	@Accessor("preparationNanos")
	AtomicLong nick22985lib$preparationNanos();

	@Accessor("reloadNanos")
	AtomicLong nick22985lib$reloadNanos();
}
