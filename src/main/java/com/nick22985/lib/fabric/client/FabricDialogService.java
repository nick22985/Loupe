package com.nick22985.lib.fabric.client;

//? if >=1.21.6 {
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.nick22985.lib.fabric.util.McClientUtil;
import net.minecraft.client.gui.screens.dialog.DialogScreens;
import net.minecraft.server.dialog.Dialog;
//?}
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.platform.CapturedDialog;
import com.nick22985.lib.platform.DialogPreviewEvent;
import com.nick22985.lib.platform.DialogService;
import java.util.List;
import java.util.function.Consumer;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class FabricDialogService implements DialogService {
	@Override
	public boolean supported() {
		//? if >=1.21.6 {
		return true;
		//?} else
		//return false;
	}

	@Override
	public String open(String json, Consumer<DialogPreviewEvent> listener) {
		//? if >=1.21.6 {
		JsonElement element;
		try {
			element = JsonParser.parseString(json);
		} catch (RuntimeException e) {
			return e.getMessage();
		}
		DataResult<Dialog> result = Dialog.DIRECT_CODEC.parse(LibRuntime.INSTANCE.registries().get().createSerializationContext(JsonOps.INSTANCE), element);
		if (result.result().isEmpty()) {
			return result.error().map(DataResult.Error::message).orElse("?");
		}
		McClientUtil.setScreen(DialogScreens.createFromData(result.result().get(), McClientUtil.screen(), new McDialogAccess(listener)));
		return null;
		//?} else
		//return "Dialogs need Minecraft 1.21.6 or newer";
	}

	@Override
	public List<CapturedDialog> captured() {
		return LibRuntime.INSTANCE.dialogLog().list();
	}

	//? if >=1.21.6 {
	public static void capture(Dialog dialog) {
		try {
			Dialog.DIRECT_CODEC.encodeStart(LibRuntime.INSTANCE.registries().get().createSerializationContext(JsonOps.INSTANCE), dialog).result().ifPresent(json -> LibRuntime.INSTANCE.dialogLog().add(dialog.common().title().getString(), json.toString()));
		} catch (RuntimeException e) {
			LibRuntime.INSTANCE.log().warn("Could not record a dialog: " + e.getMessage());
		}
	}
	//?}
}
