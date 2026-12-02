package com.nick22985.forensics.api;

import com.nick22985.forensics.api.util.ChunkUtil;
import com.nick22985.lib.platform.BlockPos;
import java.time.Instant;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record Edit(Instant time, TimePrecision precision, String player, Action action, BlockId block, BlockId replacedBy, BlockPos pos, String world, String source, String extra) {
	public EditKey key() {
		return new EditKey(this.time, this.player.toLowerCase(Locale.ROOT), this.action, this.block.id(), this.pos, this.world);
	}

	public Edit at(BlockPos pos, String world) {
		return new Edit(this.time, this.precision, this.player, this.action, this.block, this.replacedBy, pos, world, this.source, this.extra);
	}

	public long chunk() {
		return ChunkUtil.key(this.pos.x() >> 4, this.pos.z() >> 4);
	}
}
