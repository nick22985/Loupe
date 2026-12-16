package com.nick22985.forensics.core;

import com.nick22985.forensics.api.BlockNames;
import com.nick22985.forensics.api.Cursor;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.Lookups;
import com.nick22985.forensics.api.OreIndex;
import com.nick22985.forensics.api.OreKinds;
import com.nick22985.forensics.api.HudPlacements;
import com.nick22985.forensics.api.ItemList;
import com.nick22985.forensics.api.PlayerColours;
import com.nick22985.forensics.api.Ratios;
import com.nick22985.forensics.api.QueryArea;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.ServerClock;
import com.nick22985.forensics.api.ServerProfiles;
import com.nick22985.forensics.api.SessionArchive;
import com.nick22985.forensics.api.SessionFiles;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.Undo;
import com.nick22985.forensics.api.Sources;
import com.nick22985.forensics.api.Teleporter;
import com.nick22985.forensics.api.WorldMap;
import com.nick22985.forensics.api.query.Query;
import com.nick22985.forensics.api.query.QueryDriver;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.forensics.api.source.ParserContext;
import com.nick22985.forensics.core.commands.AnnotationCommands;
import com.nick22985.forensics.core.commands.AreaCommands;
import com.nick22985.forensics.core.commands.CalcCommands;
import com.nick22985.forensics.core.commands.ConfigCommands;
import com.nick22985.forensics.core.commands.EditCommands;
import com.nick22985.forensics.core.commands.FileCommands;
import com.nick22985.forensics.core.commands.LegendCommands;
import com.nick22985.forensics.core.commands.OreCommands;
import com.nick22985.forensics.core.commands.QueryCommands;
import com.nick22985.forensics.core.commands.SelectionCommands;
import com.nick22985.forensics.core.commands.SwitchCommands;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.RegistryService;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ForensicsModule implements Module {
	public static final String SESSIONS = "sessions";
	public static final String SERVERS = "servers";
	public static final String ITEM_LIST = "item-list.fsn";
	public static final String SOURCES = "sources";

	@Override
	public String id() {
		return "forensics";
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public boolean canDisable() {
		return false;
	}

	@Override
	public void init(ModuleContext ctx) {
		ForensicsSettings settings = ctx.services().provide(ForensicsSettings.class, new ForensicsSettings(ctx.config()));
		ItemList list = ctx.services().provide(ItemList.class, this.itemList(ctx));
		Sessions sessions = ctx.services().provide(Sessions.class, new Sessions(list));
		sessions.worlds(settings.worldMap());
		Selection selection = ctx.services().provide(Selection.class, new Selection());
		Undo undo = ctx.services().provide(Undo.class, new Undo());
		QueryArea area = ctx.services().provide(QueryArea.class, new QueryArea());
		BlockNames names = ctx.services().provide(BlockNames.class, this.blockNames(ctx));
		SessionFiles files = ctx.services().provide(SessionFiles.class, new SessionFiles(ctx.dataDir().resolve(SESSIONS)));
		ServerProfiles profiles = ctx.services().provide(ServerProfiles.class, new ServerProfiles(ctx.dataDir().resolve(SERVERS)));
		ServerClock clock = ctx.services().provide(ServerClock.class, new ServerClock());
		ctx.services().provide(SessionArchive.class, new SessionArchive(sessions, files, clock, names));
		ParserContext parsing = new ParserContext(clock::zone, names::resolve, () -> {
			String dimension = sessions.dimension();
			return dimension == null ? WorldMap.OVERWORLD : dimension;
		});
		Sources sources = ctx.services().provide(Sources.class, new Sources(ctx.registry(LogSource.REGISTRY), ctx.dataDir().resolve(SOURCES), ctx.log(), parsing));
		QueryDriver driver = ctx.services().provide(QueryDriver.class, new QueryDriver(System::currentTimeMillis, command -> ctx.client().commands().send(command), settings::driver, settings::on));
		ctx.services().provide(Teleporter.class, new Teleporter(() -> sessions.server() == null ? null : profiles.get(sessions.server()).teleport(),
			root -> ctx.client().commands().serverKnows(root),
			command -> driver.submit(Query.fire(command))));
		ctx.services().provide(Lookups.class, new Lookups(driver, sources, area, () -> ctx.client().player().position().block(), () -> ctx.client().world().dimension()));
		ctx.services().provide(PlayerColours.class, new PlayerColours());
		ctx.services().provide(HudPlacements.class, new HudPlacements());
		OreIndex ores = ctx.services().provide(OreIndex.class, new OreIndex(this.oreKinds(ctx), settings.oreOrder()::get));
		ctx.services().provide(Ratios.class, new Ratios(settings, ores, driver, sources, clock));
		ctx.services().provide(Cursor.class, new Cursor(sessions, selection));

		new SessionTracker(ctx, sessions).register();
		ServerTime time = new ServerTime(sources, clock, driver);
		SourceSelector selector = new SourceSelector(ctx, time);
		selector.register();
		settings.worldMapSetting().onChange(rules -> selector.applyWorlds());
		new ChatIntake(ctx, new ChatRewriter(ctx)).register();
		new TraceHighlights(ctx).register();
		ctx.hooks().on(CoreHooks.CLIENT_TICK, event -> driver.tick());
		settings.enabled().onChange(on -> {
			if (!on) {
				driver.reset();
			}
		});
		ctx.hooks().on(CoreHooks.WORLD_LEAVE, event -> {
			selection.clear();
			undo.clear();
			area.clear();
		});

		new QueryCommands(ctx, time, selector).register();
		new AreaCommands(ctx).register();
		new SelectionCommands(ctx).register();
		new EditCommands(ctx).register();
		new AnnotationCommands(ctx).register();
		new FileCommands(ctx).register();
		new OreCommands(ctx).register();
		new ConfigCommands(ctx).register();
		new CalcCommands(ctx).register();
		new LegendCommands(ctx).register();
		new SwitchCommands(ctx).register();
		new ForensicsKeys(ctx).register();
	}

	@Override
	public void ready(ModuleContext ctx) {
		new ForensicsTree(ctx, new ForensicsHelp(ctx)).build();
	}

	private ItemList itemList(ModuleContext ctx) {
		ItemList list = new ItemList();
		Path path = ctx.dataDir().resolve(ITEM_LIST);
		try {
			list.load(path);
		} catch (IOException e) {
			ctx.log().warn("Couldn't load " + path + ": " + e.getMessage());
		}
		list.listener(() -> {
			try {
				list.save(path);
			} catch (IOException e) {
				ctx.log().warn("Couldn't save " + path + ": " + e.getMessage());
			}
		});
		return list;
	}

	private BlockNames blockNames(ModuleContext ctx) {
		try {
			return BlockNames.fromResource(id -> ctx.client().registries().contains(RegistryService.BLOCK, id));
		} catch (IOException | JsonException e) {
			ctx.log().warn("Couldn't load " + BlockNames.ALIASES + ": " + e.getMessage());
			return new BlockNames(id -> ctx.client().registries().contains(RegistryService.BLOCK, id), Map.of());
		}
	}

	private OreKinds oreKinds(ModuleContext ctx) {
		try {
			return OreKinds.fromResource();
		} catch (IOException | JsonException e) {
			ctx.log().warn("Couldn't load " + OreKinds.RESOURCE + ": " + e.getMessage());
			return new OreKinds(List.of());
		}
	}
}
