package com.nick22985.nbteditor.containers;

import com.nick22985.nbteditor.api.container.ContainerSubject;
import com.nick22985.lib.data.Feature;
import com.nick22985.lib.nbt.CompoundTag;
import com.nick22985.lib.util.BlockEntityUtil;
import com.nick22985.lib.util.ContainerUtil;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class BlockHost implements ContainerHost {
	private final String blockEntityId;

	public BlockHost(String blockEntityId) {
		this.blockEntityId = blockEntityId;
	}

	@Override
	public CompoundTag read(ContainerSubject subject) {
		return BlockEntityUtil.read(subject.root(), subject.item(), subject.version());
	}

	@Override
	public void write(ContainerSubject subject, CompoundTag data) {
		BlockEntityUtil.write(subject.root(), subject.item(), subject.version(), this.blockEntityId, subject.item() ? ContainerUtil.pruneEmpty(data) : data);
	}

	@Override
	public boolean containerComponent(ContainerSubject subject) {
		return subject.item() && Feature.ITEM_COMPONENTS.in(subject.version());
	}
}
