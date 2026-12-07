package com.nick22985.lib.fabric.client;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.server.packs.resources.PreparableReloadListener;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class ReloadStageProbe {
	private final ReloadTracker tracker;
	private final int generation;
	private final PreparableReloadListener listener;
	private final AtomicLong preparing = new AtomicLong();
	private final AtomicLong applying = new AtomicLong();

	public ReloadStageProbe(ReloadTracker tracker, int generation, PreparableReloadListener listener) {
		this.tracker = tracker;
		this.generation = generation;
		this.listener = listener;
	}

	public boolean watches(PreparableReloadListener listener) {
		return this.listener == listener;
	}

	public Executor preparing(Executor executor) {
		return this.timed(executor, this.preparing);
	}

	public Executor applying(Executor executor) {
		return this.timed(executor, this.applying);
	}

	public void watch(CompletableFuture<?> done) {
		done.whenComplete((result, error) -> this.tracker.stage(this.generation, this.listener.getName(), this.preparing.get(), this.applying.get()));
	}

	private Executor timed(Executor executor, AtomicLong total) {
		return task -> executor.execute(() -> {
			long started = System.nanoTime();
			try {
				task.run();
			} finally {
				total.addAndGet(System.nanoTime() - started);
			}
		});
	}
}
