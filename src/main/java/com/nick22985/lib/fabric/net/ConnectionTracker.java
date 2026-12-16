package com.nick22985.lib.fabric.net;

import com.nick22985.lib.platform.ConnectionEvent;
import com.nick22985.lib.platform.ConnectionStep;
import java.net.SocketAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.login.ServerboundHelloPacket;
import net.minecraft.network.protocol.status.ServerboundStatusRequestPacket;
//? if >=1.21.2 {
import net.minecraft.network.protocol.login.ClientboundLoginFinishedPacket;
//?} else
//import net.minecraft.network.protocol.login.ClientboundGameProfilePacket;

/**
 * @author nick22985 Created on 12/15/26 for NBT-Editor
 */
public final class ConnectionTracker {
	private static final int STACK_LIMIT = 40;
	private static final String HANDLER_MARK = "nick22985lib$";

	private final List<Consumer<ConnectionEvent>> watchers = new CopyOnWriteArrayList<>();
	private final Map<Connection, Integer> ids = Collections.synchronizedMap(new WeakHashMap<>());
	private final Set<Integer> disconnected = ConcurrentHashMap.newKeySet();
	private final AtomicInteger next = new AtomicInteger();

	public void watch(Consumer<ConnectionEvent> watcher) {
		this.watchers.add(watcher);
	}

	public void join() {
		if (!this.watchers.isEmpty()) {
			this.emit(0, ConnectionStep.JOIN, null, null, ConnectionTracker.stack(new Throwable().getStackTrace()));
		}
	}

	public void opened(Connection connection) {
		if (!this.watchers.isEmpty()) {
			this.emit(this.id(connection), ConnectionStep.OPENED, null, null, ConnectionTracker.stack(new Throwable().getStackTrace()));
		}
	}

	public void connected(Connection connection, SocketAddress address) {
		if (!this.watchers.isEmpty()) {
			this.emit(this.id(connection), ConnectionStep.CONNECTED, address, null, List.of());
		}
	}

	public void sent(Connection connection, Packet<?> packet) {
		if (this.watchers.isEmpty()) {
			return;
		}
		if (packet instanceof ServerboundHelloPacket) {
			this.emit(this.id(connection), ConnectionStep.LOGIN, connection.getRemoteAddress(), null, ConnectionTracker.stack(new Throwable().getStackTrace()));
		} else if (packet instanceof ServerboundStatusRequestPacket) {
			this.emit(this.id(connection), ConnectionStep.STATUS, connection.getRemoteAddress(), null, ConnectionTracker.stack(new Throwable().getStackTrace()));
		}
	}

	public void received(Connection connection, Packet<?> packet) {
		//? if >=1.21.2 {
		boolean finished = packet instanceof ClientboundLoginFinishedPacket;
		//?} else
		//boolean finished = packet instanceof ClientboundGameProfilePacket;
		if (finished && !this.watchers.isEmpty()) {
			this.emit(this.id(connection), ConnectionStep.LOGGED_IN, connection.getRemoteAddress(), null, List.of());
		}
	}

	public void disconnect(Connection connection, Component reason) {
		if (this.watchers.isEmpty()) {
			return;
		}
		int id = this.id(connection);
		if (this.disconnected.add(id)) {
			this.emit(id, ConnectionStep.DISCONNECT, connection.getRemoteAddress(), reason == null ? null : reason.getString(), ConnectionTracker.stack(new Throwable().getStackTrace()));
		}
	}

	public void error(Connection connection, Throwable error) {
		if (!this.watchers.isEmpty()) {
			this.emit(this.id(connection), ConnectionStep.ERROR, connection.getRemoteAddress(), String.valueOf(error), ConnectionTracker.stack(error.getStackTrace()));
		}
	}

	public void closed(Connection connection) {
		if (this.watchers.isEmpty()) {
			return;
		}
		int id = this.id(connection);
		this.disconnected.remove(id);
		this.emit(id, ConnectionStep.CLOSED, connection.getRemoteAddress(), null, List.of());
	}

	private int id(Connection connection) {
		return this.ids.computeIfAbsent(connection, key -> this.next.incrementAndGet());
	}

	private void emit(int id, ConnectionStep step, SocketAddress address, String detail, List<String> stack) {
		ConnectionEvent event = new ConnectionEvent(System.currentTimeMillis(), id, step, address == null ? null : address.toString(), detail, Thread.currentThread().getName(), stack);
		Minecraft.getInstance().execute(() -> {
			for (Consumer<ConnectionEvent> watcher : this.watchers) {
				watcher.accept(event);
			}
		});
	}

	private static List<String> stack(StackTraceElement[] frames) {
		List<String> lines = new ArrayList<>();
		for (StackTraceElement frame : frames) {
			if (frame.getClassName().equals(ConnectionTracker.class.getName()) || frame.getMethodName().contains(HANDLER_MARK)) {
				continue;
			}
			lines.add(frame.toString());
			if (lines.size() >= STACK_LIMIT) {
				break;
			}
		}
		return lines;
	}
}
