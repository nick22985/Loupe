package com.nick22985.lib.fabric.client;

import com.nick22985.lib.fabric.keybind.FabricKeybindService;
import com.nick22985.lib.fabric.net.FabricChannelService;
import com.nick22985.lib.fabric.net.FabricPacketService;
import com.nick22985.lib.fabric.ui.McUiHost;
import com.nick22985.lib.keybind.KeybindService;
import com.nick22985.lib.platform.ChannelService;
import com.nick22985.lib.platform.PacketService;
import com.nick22985.lib.platform.ChatService;
import com.nick22985.lib.platform.ClientPlatform;
import com.nick22985.lib.platform.DataFixService;
import com.nick22985.lib.platform.DialogService;
import com.nick22985.lib.platform.ItemService;
import com.nick22985.lib.platform.NbtCompletionService;
import com.nick22985.lib.platform.PackService;
import com.nick22985.lib.platform.PlayerService;
import com.nick22985.lib.platform.RegistryService;
import com.nick22985.lib.platform.ResourceService;
import com.nick22985.lib.platform.ScreenService;
import com.nick22985.lib.platform.ScreenshotService;
import com.nick22985.lib.platform.SoundService;
import com.nick22985.lib.platform.SystemService;
import com.nick22985.lib.platform.ViewService;
import com.nick22985.lib.platform.WorldService;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class FabricClientPlatform implements ClientPlatform {
	private final ItemService items = new FabricItemService();
	private final RegistryService registries = new FabricRegistryService();
	private final PlayerService player = new FabricPlayerService();
	private final WorldService world = new FabricWorldService();
	private final ChatService chat = new FabricChatService();
	private final SoundService sounds = new FabricSoundService();
	private final SystemService system = new FabricSystemService();
	private final McUiHost host = new McUiHost(this.sounds, this.system);
	private final ScreenService screens = new FabricScreenService(this.host);
	private final FabricCommandService commands = new FabricCommandService(this.chat);
	private final KeybindService keybinds = new FabricKeybindService();
	private final NbtCompletionService completions = new FabricNbtCompletionService();
	private final DataFixService dataFixes = new FabricDataFixService();
	private final ResourceService resources = new FabricResourceService();
	private final ScreenshotService screenshots = new FabricScreenshotService();
	private final ChannelService channels = new FabricChannelService();
	private final PacketService packets = new FabricPacketService();
	private final DialogService dialogs = new FabricDialogService();
	private final PackService packs = new FabricPackService();
	private final ViewService view = new FabricViewService();

	public McUiHost host() {
		return this.host;
	}

	@Override
	public ItemService items() {
		return this.items;
	}

	@Override
	public RegistryService registries() {
		return this.registries;
	}

	@Override
	public PlayerService player() {
		return this.player;
	}

	@Override
	public WorldService world() {
		return this.world;
	}

	@Override
	public ChatService chat() {
		return this.chat;
	}

	@Override
	public SoundService sounds() {
		return this.sounds;
	}

	@Override
	public SystemService system() {
		return this.system;
	}

	@Override
	public ScreenService screens() {
		return this.screens;
	}

	@Override
	public FabricCommandService commands() {
		return this.commands;
	}

	@Override
	public KeybindService keybinds() {
		return this.keybinds;
	}

	@Override
	public NbtCompletionService completions() {
		return this.completions;
	}

	@Override
	public DataFixService dataFixes() {
		return this.dataFixes;
	}

	@Override
	public ResourceService resources() {
		return this.resources;
	}

	@Override
	public ScreenshotService screenshots() {
		return this.screenshots;
	}

	@Override
	public ChannelService channels() {
		return this.channels;
	}

	@Override
	public PacketService packets() {
		return this.packets;
	}

	@Override
	public DialogService dialogs() {
		return this.dialogs;
	}

	@Override
	public PackService packs() {
		return this.packs;
	}

	@Override
	public ViewService view() {
		return this.view;
	}
}
