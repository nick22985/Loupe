package com.nick22985.builder.cui;

import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.render.MeshBuilder;
import com.nick22985.lib.render.WorldLayer;
import java.util.Objects;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class SelectionLayer implements WorldLayer {
	private static final float HIDDEN_ALPHA = 0.3F;
	private final ModuleContext ctx;
	private final CuiSettings settings;
	private final Selections selections;
	private final boolean hidden;

	public SelectionLayer(ModuleContext ctx, CuiSettings settings, Selections selections, boolean hidden) {
		this.ctx = ctx;
		this.settings = settings;
		this.selections = selections;
		this.hidden = hidden;
	}

	@Override
	public boolean visible() {
		if (!this.settings.shown().get() || this.hidden && !this.settings.throughWalls() || this.selections.empty() || !this.ctx.client().world().present()) {
			return false;
		}
		String dimension = this.selections.dimension();
		return dimension == null || Objects.equals(dimension, this.ctx.client().world().dimension());
	}

	@Override
	public long revision() {
		return this.selections.revision() + this.settings.revision();
	}

	@Override
	public void build(MeshBuilder mesh) {
		Palette base = this.settings.palette();
		Region main = this.selections.main();
		if (main != null) {
			this.draw(mesh, main, base, this.settings.grid());
		}
		for (Region region : this.selections.multis()) {
			this.draw(mesh, region, region.palette() == null ? base : region.palette().over(base), region.gridSpacing() > 0);
		}
	}

	@Override
	public boolean depthTest() {
		return !this.hidden;
	}

	private void draw(MeshBuilder mesh, Region region, Palette palette, boolean grid) {
		if (this.hidden) {
			new ShapeDrawer(mesh, palette.faded(HIDDEN_ALPHA), false).draw(region);
		} else {
			new ShapeDrawer(mesh, palette, grid).draw(region);
		}
	}
}
