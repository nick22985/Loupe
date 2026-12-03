package com.nick22985.forensics.api;

import com.nick22985.lib.config.Setting;
import com.nick22985.lib.text.Text;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/3/26 for NBT-Editor
 */
public final class HudPlacements {
	private final List<HudPlacement> placements = new ArrayList<>();

	public HudPlacement register(String id, Text title, Setting<Double> x, Setting<Double> y) {
		HudPlacement placement = new HudPlacement(id, title, x, y);
		this.placements.removeIf(existing -> existing.id().equals(id));
		this.placements.add(placement);
		return placement;
	}

	public List<HudPlacement> all() {
		return List.copyOf(this.placements);
	}

	public void reset() {
		for (HudPlacement placement : this.placements) {
			placement.reset();
		}
	}
}
