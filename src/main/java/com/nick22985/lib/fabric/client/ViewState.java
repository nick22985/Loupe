package com.nick22985.lib.fabric.client;

import java.util.OptionalLong;
import java.util.Set;
import net.minecraft.world.level.block.Block;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class ViewState {
	private static final double FULLBRIGHT_GAMMA = 16.0;
	private static final long DAY_LENGTH = 24000;
	private volatile Set<Block> revealed = Set.of();
	private volatile boolean entities;
	private volatile boolean fullbright;
	private volatile OptionalLong fixedTime = OptionalLong.empty();
	private volatile double zoom = 1;

	public boolean reveal(Set<Block> blocks) {
		if (blocks.equals(this.revealed)) {
			return false;
		}
		this.revealed = blocks;
		return true;
	}

	public void revealEntities(boolean enabled) {
		this.entities = enabled;
	}

	public boolean revealsEntities() {
		return this.entities;
	}

	public void fullbright(boolean enabled) {
		this.fullbright = enabled;
	}

	public void fixedTime(OptionalLong ticks) {
		this.fixedTime = ticks;
	}

	public void zoom(double factor) {
		this.zoom = factor;
	}

	public Set<Block> revealed() {
		return this.revealed;
	}

	public boolean reveals(Block block) {
		return this.revealed.contains(block);
	}

	public double gamma(double gamma) {
		return this.fullbright ? Math.max(gamma, FULLBRIGHT_GAMMA) : gamma;
	}

	public long dayTime(long ticks) {
		OptionalLong fixed = this.fixedTime;
		return fixed.isPresent() ? Math.floorDiv(ticks, DAY_LENGTH) * DAY_LENGTH + fixed.getAsLong() : ticks;
	}

	public boolean timeFixed() {
		return this.fixedTime.isPresent();
	}

	public double fov(double fov) {
		return fov / this.zoom;
	}
}
