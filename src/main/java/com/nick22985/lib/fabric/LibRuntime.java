package com.nick22985.lib.fabric;

import com.nick22985.lib.config.ConfigStore;
import com.nick22985.lib.fabric.client.ReloadTracker;
import com.nick22985.lib.fabric.client.ViewState;
import com.nick22985.lib.fabric.slot.SlotGuard;
import com.nick22985.lib.fabric.net.ConnectionTracker;
import com.nick22985.lib.fabric.net.FabricTransport;
import com.nick22985.lib.fabric.net.PacketTap;
import com.nick22985.lib.fabric.server.FabricServerPlatform;
import com.nick22985.lib.hook.ChatKind;
import com.nick22985.lib.hook.Hooks;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleSource;
import com.nick22985.lib.net.NetService;
import com.nick22985.lib.platform.ClientPlatform;
import com.nick22985.lib.platform.DialogLog;
import com.nick22985.lib.platform.PickListener;
import com.nick22985.lib.platform.PlayerInfo;
import com.nick22985.lib.platform.ReloadLog;
import com.nick22985.lib.ui.settings.SettingsCommand;
import com.nick22985.lib.ui.tool.ToolCommand;
import com.nick22985.lib.update.UpdateModule;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class LibRuntime {
	public static final LibRuntime INSTANCE = new LibRuntime();
	public static final String MODULE_ENTRYPOINT = FabricGameInfo.MOD_ID + ":module";
	private static final String MODULE_INDEX = FabricGameInfo.MOD_ID + "/modules.index";

	private final FabricGameInfo game = new FabricGameInfo();
	private final FabricLog log = new FabricLog("nick22985 Lib");
	private final McRegistryAccess registries = new McRegistryAccess(this.game.isClient());
	private final FabricScheduler scheduler = new FabricScheduler(this.registries, this.game.isClient(), this.log.child("scheduler"));
	private final FabricTransport transport = new FabricTransport(this.registries::server);
	private final Hooks hooks = new Hooks(this.log.child("hooks"));
	private final NetService net = new NetService(this.transport, this.log.child("net"));
	private final SlotGuard slots = new SlotGuard(this.hooks);
	private final PacketTap tap = new PacketTap();
	private final ConnectionTracker connections = new ConnectionTracker();
	private final DialogLog dialogLog = new DialogLog();
	private final ReloadLog reloadLog = new ReloadLog();
	private final ReloadTracker reloads = new ReloadTracker(this.reloadLog);
	private final ViewState view = new ViewState();
	private final CompletableFuture<Kernel> started = new CompletableFuture<>();
	private ChatHandler chatHandler = (message, kind, sender) -> false;
	private BiConsumer<Screen, List<Path>> dropHandler = (screen, paths) -> {
	};
	private BiPredicate<Screen, Slot> clickHandler = (screen, slot) -> false;
	private BooleanSupplier longChat = () -> false;
	private Predicate<String> clientCommand = command -> false;
	private Predicate<String> sentCommand = command -> false;
	private PickListener pickListener;
	private boolean commonReady;
	private Kernel kernel;

	private LibRuntime() {
	}

	public McRegistryAccess registries() {
		return this.registries;
	}

	public FabricGameInfo game() {
		return this.game;
	}

	public FabricLog log() {
		return this.log;
	}

	public FabricScheduler scheduler() {
		return this.scheduler;
	}

	public FabricTransport transport() {
		return this.transport;
	}

	public Hooks hooks() {
		return this.hooks;
	}

	public NetService net() {
		return this.net;
	}

	public SlotGuard slots() {
		return this.slots;
	}

	public PacketTap tap() {
		return this.tap;
	}

	public ConnectionTracker connections() {
		return this.connections;
	}

	public DialogLog dialogLog() {
		return this.dialogLog;
	}

	public ReloadLog reloadLog() {
		return this.reloadLog;
	}

	public ReloadTracker reloads() {
		return this.reloads;
	}

	public ViewState view() {
		return this.view;
	}

	public Kernel kernel() {
		return this.kernel;
	}

	public CompletableFuture<Kernel> started() {
		return this.started;
	}

	public void chatHandler(ChatHandler handler) {
		this.chatHandler = handler;
	}

	public boolean chatReceived(Component message, ChatKind kind, PlayerInfo sender) {
		try {
			return this.chatHandler.handle(message, kind, sender);
		} catch (RuntimeException e) {
			this.log.error("Chat hook failed", e);
			return false;
		}
	}

	public void dropHandler(BiConsumer<Screen, List<Path>> handler) {
		this.dropHandler = handler;
	}

	public void filesDropped(Screen screen, List<Path> paths) {
		try {
			this.dropHandler.accept(screen, paths);
		} catch (RuntimeException e) {
			this.log.error("File drop hook failed", e);
		}
	}

	public void clickHandler(BiPredicate<Screen, Slot> handler) {
		this.clickHandler = handler;
	}

	public boolean slotClicked(Screen screen, Slot slot) {
		try {
			return this.clickHandler.test(screen, slot);
		} catch (RuntimeException e) {
			this.log.error("Slot click hook failed", e);
			return false;
		}
	}

	public void longChat(BooleanSupplier enabled) {
		this.longChat = enabled;
	}

	public boolean longChat() {
		return this.longChat.getAsBoolean();
	}

	public void pickListener(PickListener listener) {
		this.pickListener = listener;
	}

	public PickListener pickListener() {
		return this.pickListener;
	}

	public void clientCommands(Predicate<String> handles) {
		this.clientCommand = handles;
	}

	public boolean clientCommand(String message) {
		return message.startsWith("/") && this.clientCommand.test(message.substring(1));
	}

	public void sentCommands(Predicate<String> runner) {
		this.sentCommand = runner;
	}

	public boolean commandSent(String command) {
		return this.sentCommand.test(command);
	}

	public void initCommon() {
		if (this.commonReady) {
			return;
		}
		this.commonReady = true;
		this.transport.registerCommon();
		new FabricServerHooks(() -> this.hooks, () -> this.net, this.registries, this.scheduler, !this.game.isClient()).register();
	}

	public void start(ClientPlatform client) {
		if (this.kernel != null) {
			return;
		}
		FabricPlatform platform = new FabricPlatform(this.game, this.log, this.scheduler, this.transport, client, new FabricServerPlatform(this.registries));
		ConfigStore config = new ConfigStore(this.game.configDir().resolve("config.json"), this.log.child("config"));
		config.load();
		this.kernel = new Kernel(platform, config, this.hooks, this.net);
		this.kernel.start(this.discover());
		new SettingsCommand(this.kernel).register();
		new ToolCommand(this.kernel).register();
		this.started.complete(this.kernel);
	}

	public void stop() {
		if (this.kernel != null) {
			this.kernel.stop();
		}
	}

	private List<ModuleSource> discover() {
		Set<String> lines = new LinkedHashSet<>();
		try {
			Enumeration<URL> indexes = LibRuntime.class.getClassLoader().getResources(MODULE_INDEX);
			while (indexes.hasMoreElements()) {
				this.readIndex(indexes.nextElement(), lines);
			}
		} catch (IOException e) {
			this.log.error("Could not list module indexes", e);
		}
		List<ModuleSource> modules = new ArrayList<>();
		modules.add(new ModuleSource(FabricGameInfo.MOD_ID, new UpdateModule()));
		for (String line : lines) {
			String[] parts = line.split("\\s+", 2);
			if (parts.length != 2) {
				this.log.warn("Bad module index line " + line);
				continue;
			}
			try {
				Class<?> type = Class.forName(parts[1], true, LibRuntime.class.getClassLoader());
				modules.add(new ModuleSource(parts[0], (Module) type.getDeclaredConstructor().newInstance()));
			} catch (ReflectiveOperationException | ClassCastException | LinkageError e) {
				this.log.error("Could not load module " + parts[1], e);
			}
		}
		for (EntrypointContainer<Module> container : FabricLoader.getInstance().getEntrypointContainers(MODULE_ENTRYPOINT, Module.class)) {
			modules.add(new ModuleSource(container.getProvider().getMetadata().getId(), container.getEntrypoint()));
		}
		return modules;
	}

	private void readIndex(URL url, Set<String> names) {
		try (InputStream in = url.openStream(); BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
			String line;
			while ((line = reader.readLine()) != null) {
				String trimmed = line.trim();
				if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
					names.add(trimmed);
				}
			}
		} catch (IOException e) {
			this.log.error("Could not read module index " + url, e);
		}
	}
}
