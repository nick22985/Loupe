package com.nick22985.lib.ui.container;

import com.nick22985.lib.module.RegistryKey;
import com.nick22985.lib.platform.GameItem;
import java.util.function.ToIntFunction;

/**
 * @author nick22985 Created on 12/13/26 for NBT-Editor
 */
public record SlotHighlight(ToIntFunction<GameItem> colour) {
	public static final RegistryKey<SlotHighlight> REGISTRY = RegistryKey.of("slot_highlight", SlotHighlight.class);
}
