package com.nick22985.builder.cui;

import com.nick22985.lib.hook.ClientTickEvent;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.module.ModuleContext;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class CuiChannel {
	private static final int RETRY_TICKS = 10;
	private static final int MAX_RETRIES = 30;
	private final ModuleContext ctx;
	private final Selections selections;
	private final CuiProtocol protocol;
	private String dimension;
	private int retry;
	private int retries;

	public CuiChannel(ModuleContext ctx, Selections selections) {
		this.ctx = ctx;
		this.selections = selections;
		this.protocol = new CuiProtocol(selections);
	}

	public void register() {
		this.ctx.client().channels().listen(CuiProtocol.CHANNEL, this::receive);
		this.ctx.hooks().on(CoreHooks.WORLD_JOIN, event -> this.reset());
		this.ctx.hooks().on(CoreHooks.WORLD_LEAVE, event -> this.reset());
		this.ctx.hooks().on(CoreHooks.CLIENT_TICK, this::tick);
	}

	public boolean handshake() {
		try {
			if (!this.ctx.client().channels().canSend(CuiProtocol.CHANNEL)) {
				return false;
			}
			this.ctx.client().channels().send(CuiProtocol.CHANNEL, CuiProtocol.HANDSHAKE.getBytes(StandardCharsets.UTF_8));
			return true;
		} catch (RuntimeException e) {
			this.ctx.log().debug("CUI handshake failed: " + e.getMessage());
			return false;
		}
	}

	private void receive(byte[] data) {
		this.protocol.accept(new String(data, StandardCharsets.UTF_8));
		this.selections.dimension(this.dimension);
	}

	private void reset() {
		this.selections.clear();
		this.dimension = null;
		this.retry = 0;
		this.retries = 0;
	}

	private void tick(ClientTickEvent event) {
		if (!event.inWorld()) {
			return;
		}
		String current = this.ctx.client().world().dimension();
		if (!Objects.equals(current, this.dimension)) {
			boolean joined = this.dimension == null;
			this.dimension = current;
			if (!joined && this.selections.protocol()) {
				this.selections.clearShapes();
			}
			if (joined || this.selections.protocol()) {
				this.selections.dimension(current);
			}
			this.handshake();
			this.retry = RETRY_TICKS;
			this.retries = MAX_RETRIES;
		}
		if (this.retry > 0 && --this.retry == 0 && !this.handshake() && this.retries > 0) {
			this.retries--;
			this.retry = RETRY_TICKS;
		}
	}
}
