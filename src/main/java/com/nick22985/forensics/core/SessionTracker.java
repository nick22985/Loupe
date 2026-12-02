package com.nick22985.forensics.core;

import com.nick22985.forensics.api.Sessions;
import com.nick22985.lib.hook.ClientTickEvent;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.hook.WorldJoinEvent;
import com.nick22985.lib.module.ModuleContext;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class SessionTracker {
	private final ModuleContext ctx;
	private final Sessions sessions;

	public SessionTracker(ModuleContext ctx, Sessions sessions) {
		this.ctx = ctx;
		this.sessions = sessions;
	}

	public void register() {
		this.ctx.hooks().on(CoreHooks.WORLD_JOIN, this::join);
		this.ctx.hooks().on(CoreHooks.WORLD_LEAVE, event -> this.leave());
		this.ctx.hooks().on(CoreHooks.CLIENT_TICK, this::tick);
	}

	private void join(WorldJoinEvent event) {
		String address = event.serverAddress();
		this.sessions.server(event.singleplayer() || address == null || address.isBlank() ? Sessions.SINGLEPLAYER : address.trim().toLowerCase(Locale.ROOT));
		this.sessions.dimension(this.ctx.client().world().dimension());
	}

	private void leave() {
		this.sessions.server(null);
		this.sessions.dimension(null);
	}

	private void tick(ClientTickEvent event) {
		if (event.inWorld() && this.sessions.server() != null) {
			String dimension = this.ctx.client().world().dimension();
			if (dimension != null && !dimension.equals(this.sessions.dimension())) {
				this.sessions.dimension(dimension);
			}
		}
	}
}
