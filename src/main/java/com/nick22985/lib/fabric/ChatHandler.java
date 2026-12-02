package com.nick22985.lib.fabric;

import com.nick22985.lib.hook.ChatKind;
import com.nick22985.lib.platform.PlayerInfo;
import net.minecraft.network.chat.Component;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
@FunctionalInterface
public interface ChatHandler {
	boolean handle(Component message, ChatKind kind, PlayerInfo sender);
}
