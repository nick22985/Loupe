package com.nick22985.lib.fabric.client;

import com.nick22985.lib.fabric.LibRuntime;
import com.nick22985.lib.fabric.util.McBlockUtil;
import com.nick22985.lib.fabric.util.McViewUtil;
import com.nick22985.lib.platform.ViewService;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.world.level.block.Block;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class FabricViewService implements ViewService {
	private Boolean smoothBefore;

	@Override
	public void reveal(Collection<String> blockIds) {
		Set<Block> blocks = blockIds.stream().map(McBlockUtil::block).filter(Objects::nonNull).collect(Collectors.toUnmodifiableSet());
		Set<Block> before = LibRuntime.INSTANCE.view().revealed();
		if (LibRuntime.INSTANCE.view().reveal(blocks)) {
			Set<Block> changed = new HashSet<>(before);
			changed.addAll(blocks);
			changed.removeIf(block -> before.contains(block) && blocks.contains(block));
			McViewUtil.reloadBlocks(changed);
		}
	}

	@Override
	public void revealEntities(boolean enabled) {
		LibRuntime.INSTANCE.view().revealEntities(enabled);
	}

	@Override
	public void fullbright(boolean enabled) {
		LibRuntime.INSTANCE.view().fullbright(enabled);
	}

	@Override
	public void dayTime(OptionalLong ticks) {
		LibRuntime.INSTANCE.view().fixedTime(ticks);
	}

	@Override
	public void zoom(double factor, boolean smooth) {
		Options options = Minecraft.getInstance().options;
		boolean smoothZoom = factor > 1 && smooth;
		if (smoothZoom && this.smoothBefore == null) {
			this.smoothBefore = options.smoothCamera;
			options.smoothCamera = true;
		} else if (!smoothZoom && this.smoothBefore != null) {
			if (options.smoothCamera) {
				options.smoothCamera = this.smoothBefore;
			}
			this.smoothBefore = null;
		}
		LibRuntime.INSTANCE.view().zoom(Math.max(1, factor));
	}
}
