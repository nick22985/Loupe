package com.nick22985.lib.fabric.compat;

//? if >=1.20.4 {
import com.terraformersmc.modmenu.api.UpdateChannel;
import com.terraformersmc.modmenu.api.UpdateInfo;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public record ModMenuUpdate(String page) implements UpdateInfo {
	@Override
	public boolean isUpdateAvailable() {
		return true;
	}

	@Override
	public String getDownloadLink() {
		return this.page;
	}

	@Override
	public UpdateChannel getUpdateChannel() {
		return UpdateChannel.getUserPreference();
	}
}
//?}
