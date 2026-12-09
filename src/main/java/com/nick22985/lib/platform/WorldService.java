package com.nick22985.lib.platform;

import com.nick22985.lib.nbt.CompoundTag;
import java.util.List;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public interface WorldService {
	boolean present();

	CameraView camera();

	String dimension();

	Hit targeted(double reach, boolean includeFluids);

	BlockData clientBlock(BlockPos pos);

	boolean setClientBlock(BlockPos pos, BlockData block);

	SurfaceColumn surface(int x, int z, int fromY);

	boolean hasCeiling();

	void blockEffect(BlockPos pos, String blockId, boolean placed);

	CompoundTag clientEntity(int networkId);

	boolean isSingleplayer();

	boolean paused();

	String serverAddress();

	List<GameItem> nearbyPlayerItems(double range);

	void pickListener(PickListener listener);
}
