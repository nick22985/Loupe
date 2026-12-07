package com.nick22985.lib.fabric.client;

//? if >=1.21.6 {
import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.util.McClientUtil;
import com.nick22985.lib.platform.DialogPreviewAction;
import com.nick22985.lib.platform.DialogPreviewEvent;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogConnectionAccess;
import net.minecraft.client.gui.screens.dialog.DialogScreens;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.Holder;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.ServerLinks;
import net.minecraft.server.dialog.Dialog;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class McDialogAccess implements DialogConnectionAccess {
	private final Consumer<DialogPreviewEvent> listener;

	public McDialogAccess(Consumer<DialogPreviewEvent> listener) {
		this.listener = listener;
	}

	@Override
	public void disconnect(Component reason) {
		this.listener.accept(new DialogPreviewEvent(DialogPreviewAction.DISCONNECT, reason.getString(), ""));
	}

	@Override
	public void runCommand(String command, Screen screen) {
		this.listener.accept(new DialogPreviewEvent(DialogPreviewAction.COMMAND, command, ""));
		McClientUtil.setScreen(screen);
	}

	@Override
	public void openDialog(Holder<Dialog> dialog, Screen screen) {
		String id = dialog.unwrapKey().map(key -> key.identifier().toString()).orElse("");
		this.listener.accept(new DialogPreviewEvent(DialogPreviewAction.DIALOG, id, ""));
		if (dialog.isBound()) {
			LibRuntime.INSTANCE.scheduler().later(1, () -> McClientUtil.setScreen(DialogScreens.createFromData(dialog.value(), screen, this)));
		}
	}

	@Override
	public void sendCustomAction(Identifier id, Optional<Tag> payload) {
		this.listener.accept(new DialogPreviewEvent(DialogPreviewAction.CUSTOM, id.toString(), payload.map(Tag::toString).orElse("")));
	}

	@Override
	public ServerLinks serverLinks() {
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		return connection == null ? ServerLinks.EMPTY : connection.serverLinks();
	}
}
//?}
