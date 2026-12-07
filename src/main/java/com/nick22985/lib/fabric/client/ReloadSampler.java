package com.nick22985.lib.fabric.client;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class ReloadSampler implements Runnable {
	private final ReloadTracker tracker;
	private final int generation;
	private final Thread target;

	public ReloadSampler(ReloadTracker tracker, int generation, Thread target) {
		this.tracker = tracker;
		this.generation = generation;
		this.target = target;
	}

	@Override
	public void run() {
		while (this.tracker.running(this.generation)) {
			try {
				Thread.sleep(ReloadTracker.SAMPLE_MILLIS);
			} catch (InterruptedException e) {
				return;
			}
			if (this.tracker.frozen(this.generation)) {
				this.tracker.sample(this.generation, this.target.getStackTrace());
			}
		}
	}
}
