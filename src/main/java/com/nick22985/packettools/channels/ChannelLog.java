package com.nick22985.packettools.channels;

import com.nick22985.lib.platform.ChannelMessage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class ChannelLog {
	private static final int LIMIT = 2000;

	private final ArrayDeque<ChannelMessage> messages = new ArrayDeque<>();
	private final Map<String, ChannelStats> stats = new HashMap<>();
	private boolean paused;
	private long version;

	public synchronized void add(ChannelMessage message) {
		if (this.paused) {
			return;
		}
		if (this.messages.size() >= LIMIT) {
			this.messages.removeFirst();
		}
		this.messages.addLast(message);
		this.stats.merge(message.channel(), ChannelStats.EMPTY.with(message), (current, added) -> current.with(message));
		this.version++;
	}

	public synchronized List<ChannelMessage> messages() {
		return new ArrayList<>(this.messages);
	}

	public synchronized int size() {
		return this.messages.size();
	}

	public synchronized List<ChannelEntry> entries(Set<String> server, Set<String> client) {
		Set<String> names = new TreeSet<>(this.stats.keySet());
		names.addAll(server);
		names.addAll(client);
		List<ChannelEntry> entries = new ArrayList<>();
		for (String name : names) {
			entries.add(new ChannelEntry(name, server.contains(name), client.contains(name), this.stats.getOrDefault(name, ChannelStats.EMPTY)));
		}
		return entries;
	}

	public synchronized void clear() {
		this.messages.clear();
		this.stats.clear();
		this.version++;
	}

	public synchronized boolean paused() {
		return this.paused;
	}

	public synchronized void paused(boolean paused) {
		this.paused = paused;
		this.version++;
	}

	public synchronized long version() {
		return this.version;
	}
}
