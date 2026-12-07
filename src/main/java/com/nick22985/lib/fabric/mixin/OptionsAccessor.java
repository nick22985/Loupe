package com.nick22985.lib.fabric.mixin;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
@Mixin(Options.class)
public interface OptionsAccessor {
	@Mutable
	@Accessor("keyMappings")
	void nick22985lib$keyMappings(KeyMapping[] keyMappings);
}
