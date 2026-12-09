package com.nick22985.packettools.packets;

import com.nick22985.lib.platform.PacketMessage;
import com.nick22985.packettools.packets.rate.PacketRate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class PacketLog {
	private static final int LIMIT = 2000;

	private final ArrayDeque<PacketMessage> messages = new ArrayDeque<>();
	private final Map<String, PacketStats> stats = new HashMap<>();
	private volatile Set<String> hidden;
	private volatile boolean paused;
	private long version;

	public PacketLog(Set<String> hidden) {
		this.hidden = Set.copyOf(hidden);
	}

	public void hidden(Set<String> hidden) {
		this.hidden = Set.copyOf(hidden);
		synchronized (this) {
			this.version++;
		}
	}

	public boolean detailed(String name) {
		return !this.paused && !this.hidden.contains(name);
	}

	public synchronized void add(PacketMessage message) {
		if (this.paused) {
			return;
		}
		this.stats.merge(message.name(), PacketStats.EMPTY.with(message), (current, added) -> current.with(message));
		if (message.detailed()) {
			if (this.messages.size() >= LIMIT) {
				this.messages.removeFirst();
			}
			this.messages.addLast(message);
		}
		this.version++;
	}

	public synchronized List<PacketMessage> messages() {
		return new ArrayList<>(this.messages);
	}

	public synchronized int size() {
		return this.messages.size();
	}

	public synchronized int types() {
		return this.stats.size();
	}

	public synchronized List<PacketEntry> entries() {
		Set<String> hidden = this.hidden;
		List<PacketEntry> entries = new ArrayList<>();
		for (Map.Entry<String, PacketStats> entry : this.stats.entrySet()) {
			entries.add(new PacketEntry(entry.getKey(), hidden.contains(entry.getKey()), entry.getValue()));
		}
		entries.sort(Comparator.comparingInt((PacketEntry entry) -> -entry.stats().total()).thenComparing(PacketEntry::name));
		return entries;
	}

	public synchronized SavedLog snapshot(String server, long time, PacketRate rate) {
		return new SavedLog(server, time, new ArrayList<>(this.messages), new LinkedHashMap<>(this.stats), rate.seconds(), rate.events());
	}

	public synchronized void load(SavedLog log) {
		this.messages.clear();
		this.messages.addAll(log.messages());
		this.stats.clear();
		this.stats.putAll(log.stats());
		this.version++;
	}

	public synchronized void clear() {
		this.messages.clear();
		this.stats.clear();
		this.version++;
	}

	public boolean paused() {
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
