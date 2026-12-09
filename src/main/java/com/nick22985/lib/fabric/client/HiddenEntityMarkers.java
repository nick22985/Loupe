package com.nick22985.lib.fabric.client;

import com.nick22985.lib.fabric.util.McEntityUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class HiddenEntityMarkers {
	private static final double RANGE = 64;
	private static final double ITEM_LIFT = 0.25;
	private static final int FIRST_ID = -1_316_000_000;
	private final ViewState view;
	private final Map<Integer, ItemEntity> markers = new HashMap<>();
	private ClientLevel level;
	private int nextId = FIRST_ID;

	public HiddenEntityMarkers(ViewState view) {
		this.view = view;
	}

	public void register() {
		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
	}

	private void tick(Minecraft mc) {
		if (mc.level != this.level) {
			this.markers.clear();
			this.level = mc.level;
		}
		if (this.level == null || mc.player == null) {
			return;
		}
		List<Entity> hidden = new ArrayList<>();
		if (this.view.revealsEntities()) {
			for (Entity entity : this.level.entitiesForRendering()) {
				if (entity != mc.player && McEntityUtil.hidden(entity) && entity.distanceToSqr(mc.player) <= RANGE * RANGE) {
					hidden.add(entity);
				}
			}
		}
		Set<Integer> shown = new HashSet<>();
		for (Entity entity : hidden) {
			shown.add(entity.getId());
			ItemEntity marker = this.markers.get(entity.getId());
			if (marker == null || marker.isRemoved()) {
				marker = this.spawn(entity);
				this.markers.put(entity.getId(), marker);
			}
			AABB box = entity.getBoundingBox();
			marker.setPos((box.minX + box.maxX) / 2, (box.minY + box.maxY) / 2 - ITEM_LIFT, (box.minZ + box.maxZ) / 2);
		}
		this.markers.entrySet().removeIf(entry -> {
			if (shown.contains(entry.getKey())) {
				return false;
			}
			this.level.removeEntity(entry.getValue().getId(), Entity.RemovalReason.DISCARDED);
			return true;
		});
	}

	private ItemEntity spawn(Entity entity) {
		AABB box = entity.getBoundingBox();
		ItemEntity marker = new ItemEntity(this.level, (box.minX + box.maxX) / 2, (box.minY + box.maxY) / 2 - ITEM_LIFT, (box.minZ + box.maxZ) / 2, McEntityUtil.markerItem(entity));
		marker.setNoGravity(true);
		marker.setDeltaMovement(Vec3.ZERO);
		marker.setId(this.nextId--);
		//? if >=1.20.2 {
		this.level.addEntity(marker);
		//?} else
		//this.level.putNonPlayerEntity(marker.getId(), marker);
		return marker;
	}
}
