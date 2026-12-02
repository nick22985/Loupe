package com.nick22985.forensics.core;

import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.ServerClock;
import com.nick22985.forensics.api.ServerProfile;
import com.nick22985.forensics.api.ServerProfiles;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.Sources;
import com.nick22985.forensics.api.WorldMap;
import com.nick22985.forensics.api.query.QueryDriver;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.lib.hook.ClientTickEvent;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.module.ModuleContext;
import java.io.IOException;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class SourceSelector {
	public static final int DETECT_TICKS = 600;
	private static final int DETECT_INTERVAL = 20;
	private static final int JOIN_PRIORITY = 10;
	private final ModuleContext ctx;
	private final Sessions sessions;
	private final ServerProfiles profiles;
	private final Sources sources;
	private final ServerClock clock;
	private final ForensicsSettings settings;
	private final QueryDriver driver;
	private final ServerTime time;
	private int detecting = -1;

	public SourceSelector(ModuleContext ctx, ServerTime time) {
		this.ctx = ctx;
		this.sessions = ctx.services().get(Sessions.class);
		this.profiles = ctx.services().get(ServerProfiles.class);
		this.sources = ctx.services().get(Sources.class);
		this.clock = ctx.services().get(ServerClock.class);
		this.settings = ctx.services().get(ForensicsSettings.class);
		this.driver = ctx.services().get(QueryDriver.class);
		this.time = time;
	}

	public void register() {
		this.ctx.hooks().on(CoreHooks.WORLD_JOIN, JOIN_PRIORITY, event -> {
			this.profiles.reload(this.sessions.server());
			this.join();
		});
		this.ctx.hooks().on(CoreHooks.WORLD_LEAVE, event -> this.leave());
		this.ctx.hooks().on(CoreHooks.CLIENT_TICK, this::tick);
		this.profiles.onChange(server -> {
			if (server.equals(this.sessions.server())) {
				this.join();
			}
		});
	}

	public void join() {
		String server = this.sessions.server();
		if (server == null) {
			return;
		}
		ServerProfile profile = this.profiles.get(server);
		this.clock.reset();
		this.clock.configure(profile.timezone());
		this.applyWorlds();
		this.select();
	}

	public void select() {
		String server = this.sessions.server();
		if (server == null) {
			return;
		}
		ServerProfile profile = this.profiles.get(server);
		this.sources.deactivate();
		this.detecting = -1;
		if (ServerProfile.AUTO.equalsIgnoreCase(profile.source())) {
			this.detecting = DETECT_TICKS;
			return;
		}
		LogSource source = this.sources.find(profile.source());
		if (source == null) {
			this.ctx.log().warn("Unknown log source " + profile.source() + " for " + server);
			return;
		}
		this.activate(source);
	}

	public boolean detecting() {
		return this.detecting >= 0;
	}

	public void applyWorlds() {
		ServerProfile profile = this.profiles.get(this.sessions.server());
		this.sessions.worlds(profile.worlds().isEmpty() ? this.settings.worldMap() : WorldMap.parse(profile.worlds()));
	}

	private void leave() {
		this.sources.deactivate();
		this.detecting = -1;
		this.driver.cancel();
		this.clock.reset();
	}

	private void tick(ClientTickEvent event) {
		if (this.detecting < 0 || !event.inWorld()) {
			return;
		}
		if (this.detecting-- % DETECT_INTERVAL != 0) {
			return;
		}
		for (LogSource source : this.sources.all()) {
			if (source.detect(this.ctx.client().commands())) {
				this.detecting = -1;
				this.activate(source);
				return;
			}
		}
	}

	private void activate(LogSource source) {
		String server = this.sessions.server();
		this.sources.activate(source, server);
		this.ctx.log().info("Using " + source.displayName() + " for " + server);
		if (!this.profiles.exists(server)) {
			try {
				this.profiles.save(server, this.profiles.get(server));
			} catch (IOException e) {
				this.ctx.log().warn("Couldn't save the profile for " + server + ": " + e.getMessage());
			}
		}
		if (this.clock.automatic()) {
			this.time.probe(offset -> {
			});
		}
	}
}
