package com.nick22985.lib.platform;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class ReloadLog {
	private static final int LIMIT = 50;

	private final List<ReloadReport> reports = new ArrayList<>();
	private final List<Consumer<ReloadReport>> listeners = new ArrayList<>();

	public void add(ReloadReport report) {
		List<Consumer<ReloadReport>> listeners;
		synchronized (this) {
			this.reports.add(0, report);
			while (this.reports.size() > LIMIT) {
				this.reports.remove(this.reports.size() - 1);
			}
			listeners = List.copyOf(this.listeners);
		}
		for (Consumer<ReloadReport> listener : listeners) {
			listener.accept(report);
		}
	}

	public synchronized void watch(Consumer<ReloadReport> listener) {
		this.listeners.add(listener);
	}

	public synchronized List<ReloadReport> list() {
		return List.copyOf(this.reports);
	}
}
