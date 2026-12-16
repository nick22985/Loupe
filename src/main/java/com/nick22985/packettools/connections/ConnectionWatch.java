package com.nick22985.packettools.connections;

import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.ConnectionEvent;
import com.nick22985.lib.platform.ConnectionStep;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.packettools.connections.util.ConnectionTextUtil;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/15/26 for NBT-Editor
 */
public final class ConnectionWatch {
	private static final int KEEP_EVENTS = 300;
	private static final int KEEP_CONNECTIONS = 64;
	private static final long DOUBLE_JOIN_MS = 10_000;
	private static final long ROTATE_BYTES = 4L * 1024 * 1024;
	private static final int WARN_DELAY = 20;

	private final ModuleContext ctx;
	private final Path file;
	private final Deque<ConnectionRow> rows = new ArrayDeque<>();
	private final Map<Integer, ConnectionInfo> connections = new LinkedHashMap<>();
	private final List<Text> pending = new ArrayList<>();
	private long lastJoin;
	private String lastJoinOrigin;
	private boolean started;
	private long version;

	public ConnectionWatch(ModuleContext ctx) {
		this.ctx = ctx;
		this.file = ctx.dataDir().resolve("logs").resolve("connections.log");
	}

	public void register() {
		this.ctx.client().packets().watchConnections(this::add);
		this.ctx.hooks().on(CoreHooks.WORLD_JOIN, event -> this.ctx.platform().scheduler().later(WARN_DELAY, this::flush));
	}

	public Path file() {
		return this.file;
	}

	public List<ConnectionRow> rows() {
		return new ArrayList<>(this.rows);
	}

	public long version() {
		return this.version;
	}

	public int connectionCount() {
		return (int) this.rows.stream().map(row -> row.event().connection()).filter(id -> id != 0).distinct().count();
	}

	public int warningCount() {
		return (int) this.rows.stream().filter(ConnectionRow::warned).count();
	}

	public void clear() {
		this.rows.clear();
		this.version++;
	}

	private void add(ConnectionEvent event) {
		String origin = ConnectionTextUtil.origin(event.stack());
		ConnectionInfo info = event.connection() == 0 ? null : this.connections.computeIfAbsent(event.connection(), id -> new ConnectionInfo(id, event.time(), null));
		if (info != null && info.origin() == null && origin != null) {
			info.origin(origin);
		}
		if (info != null && event.address() != null) {
			info.address(event.address());
		}
		Text warning = this.check(event, info, origin);
		if (info != null && event.step() == ConnectionStep.CLOSED) {
			info.closed(true);
		}
		while (this.connections.size() > KEEP_CONNECTIONS) {
			this.connections.remove(this.connections.keySet().iterator().next());
		}
		boolean opener = event.step() == ConnectionStep.LOGIN || event.step() == ConnectionStep.STATUS;
		this.rows.addLast(new ConnectionRow(event, origin == null && opener && info != null ? info.origin() : origin, warning));
		while (this.rows.size() > KEEP_EVENTS) {
			this.rows.removeFirst();
		}
		this.version++;
		this.write(event, origin);
		if (warning != null) {
			this.warn(warning);
		}
	}

	private Text check(ConnectionEvent event, ConnectionInfo info, String origin) {
		if (event.step() == ConnectionStep.JOIN) {
			Text warning = null;
			if (this.lastJoin != 0 && event.time() - this.lastJoin < DOUBLE_JOIN_MS) {
				warning = this.ctx.tr("warn.double_join", event.time() - this.lastJoin, this.who(this.lastJoinOrigin), this.who(origin));
			}
			this.lastJoin = event.time();
			this.lastJoinOrigin = origin;
			return warning;
		}
		if (event.step() != ConnectionStep.LOGIN || info == null) {
			return null;
		}
		info.login(true);
		for (ConnectionInfo other : this.connections.values()) {
			if (other != info && other.login() && !other.closed()) {
				return this.ctx.tr("warn.second_login", info.id(), this.where(info.address()), this.who(info.origin()), other.id(), this.where(other.address()), this.who(other.origin()));
			}
		}
		return null;
	}

	private Text where(String address) {
		return address == null ? this.ctx.tr("address.unknown") : Text.literal(address);
	}

	private Text who(String origin) {
		return origin == null ? this.ctx.tr("origin.minecraft") : Text.literal(origin);
	}

	private void warn(Text message) {
		Text line = Text.join(List.of(this.ctx.tr("warn.prefix").withStyle(Style.EMPTY.withColor(Formatting.RED)), Text.literal(" "), message.withStyle(Style.EMPTY.withColor(Formatting.YELLOW))));
		this.ctx.log().warn(this.ctx.client().chat().resolve(line).plain());
		this.appendRaw("!! " + this.ctx.client().chat().resolve(message).plain() + System.lineSeparator());
		if (this.ctx.client().world().present()) {
			this.ctx.client().chat().message(line);
		} else {
			this.pending.add(line);
		}
	}

	private void flush() {
		if (this.pending.isEmpty() || !this.ctx.client().world().present()) {
			return;
		}
		for (Text line : this.pending) {
			this.ctx.client().chat().message(line);
		}
		this.pending.clear();
	}

	private void write(ConnectionEvent event, String origin) {
		StringBuilder text = new StringBuilder();
		if (!this.started) {
			this.started = true;
			this.rotate();
			text.append(System.lineSeparator()).append("=== ").append(ConnectionTextUtil.fullTime(event.time())).append(" game session ===").append(System.lineSeparator());
		}
		if (event.step() == ConnectionStep.JOIN) {
			text.append(System.lineSeparator());
		}
		text.append(ConnectionTextUtil.fileLine(event, origin));
		this.appendRaw(text.toString());
	}

	private void rotate() {
		try {
			if (Files.isRegularFile(this.file) && Files.size(this.file) > ROTATE_BYTES) {
				Files.move(this.file, this.file.resolveSibling("connections.old.log"), StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			this.ctx.log().warn("Could not rotate " + this.file + ": " + e.getMessage());
		}
	}

	private void appendRaw(String text) {
		try {
			Files.createDirectories(this.file.getParent());
			Files.writeString(this.file, text, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (IOException e) {
			this.ctx.log().warn("Could not write " + this.file + ": " + e.getMessage());
		}
	}
}
