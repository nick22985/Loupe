package com.nick22985.lib.fabric.util;

import com.nick22985.lib.hook.ChatKind;
import com.nick22985.lib.platform.PlayerInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
//? if >=26.2 {
import net.minecraft.client.gui.Hud;
//?} else
//import net.minecraft.client.gui.Gui;
//? if >=1.19.3
import com.mojang.authlib.GameProfile;
//? if <1.19 {
/*import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.ChatType;
*///?}

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class McChatUtil {
	private McChatUtil() {
	}

	public static void show(Component message, ChatKind kind) {
		//? if >=26.2 {
		Hud hud = Minecraft.getInstance().gui.hud;
		//?} else
		//Gui hud = Minecraft.getInstance().gui;
		if (kind == ChatKind.OVERLAY) {
			hud.setOverlayMessage(message, false);
		} else {
			//? if >=26.1 {
			hud.getChat().addServerSystemMessage(message);
			//?} else
			//hud.getChat().addMessage(message);
		}
	}
	//? if >=1.19.3 {

	public static PlayerInfo sender(GameProfile profile) {
		if (profile == null) {
			return null;
		}
		//? if >=1.21.9 {
		return new PlayerInfo(profile.id(), profile.name());
		//?} else
		//return new PlayerInfo(profile.getId(), profile.getName());
	}
	//?}
	//? if <1.19 {

	/*public static ChatKind kind(ChatType type) {
		if (type == ChatType.GAME_INFO) {
			return ChatKind.OVERLAY;
		}
		return type == ChatType.CHAT ? ChatKind.PLAYER : ChatKind.SYSTEM;
	}

	public static PlayerInfo sender(ChatType type, UUID uuid) {
		if (type != ChatType.CHAT || uuid == null || Util.NIL_UUID.equals(uuid)) {
			return null;
		}
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		net.minecraft.client.multiplayer.PlayerInfo info = connection == null ? null : connection.getPlayerInfo(uuid);
		return new PlayerInfo(uuid, info == null ? null : info.getProfile().getName());
	}
	*///?}
}
