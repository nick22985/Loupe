package com.nick22985.lib.fabric;

import com.nick22985.lib.fabric.client.FabricClientHooks;
import com.nick22985.lib.fabric.client.FabricClientPlatform;
import com.nick22985.lib.fabric.client.HiddenEntityMarkers;
import com.nick22985.lib.fabric.net.FabricClientChannel;
import com.nick22985.lib.fabric.render.McHudRender;
import com.nick22985.lib.fabric.render.McWorldRender;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class LibClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		LibRuntime runtime = LibRuntime.INSTANCE;
		runtime.initCommon();
		runtime.transport().client(new FabricClientChannel());
		FabricClientPlatform platform = new FabricClientPlatform();
		FabricClientHooks hooks = new FabricClientHooks(runtime::hooks, runtime::kernel, runtime::net, runtime.scheduler(), platform.world());
		hooks.register();
		new McWorldRender(runtime::kernel, runtime.log()).register();
		new McHudRender(runtime::hooks).register();
		new HiddenEntityMarkers(runtime.view()).register();
		runtime.chatHandler(hooks::chat);
		runtime.dropHandler(hooks::filesDropped);
		runtime.clickHandler(hooks::slotClicked);
		runtime.clientCommands(platform.commands()::handles);
		runtime.sentCommands(platform.commands()::runSent);
		runtime.registries().preload();
		runtime.start(platform);
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> runtime.stop());
	}
}
