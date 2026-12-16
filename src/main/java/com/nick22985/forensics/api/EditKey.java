package com.nick22985.forensics.api;

import com.nick22985.lib.platform.BlockPos;
import java.time.Instant;
import java.util.Objects;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record EditKey(Instant time, String player, Action action, String block, BlockPos pos, String extra) {
	public boolean sameChange(EditKey other) {
		return this.player.equals(other.player) && this.action == other.action && this.block.equals(other.block) && this.pos.equals(other.pos) && Objects.equals(this.extra, other.extra);
	}
}
