package com.nick22985.forensics.render;

import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.QueryArea;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.BlockPos;
import com.nick22985.lib.platform.Position;
import com.nick22985.lib.render.MeshBuilder;
import com.nick22985.lib.render.WorldLayer;
import java.util.Objects;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class AreaLayer implements WorldLayer {
	private static final int COLOUR = 0xC0FFD24A;
	private static final int BACKGROUND = 0xA8000000;
	private static final float WIDTH = 2;
	private static final float SCALE = 1.0F;
	private final ModuleContext ctx;
	private final QueryArea area;
	private final ForensicsSettings settings;

	public AreaLayer(ModuleContext ctx, QueryArea area) {
		this.ctx = ctx;
		this.area = area;
		this.settings = ctx.services().get(ForensicsSettings.class);
	}

	@Override
	public boolean visible() {
		return this.settings.on() && this.area.active() && this.ctx.client().world().present() && Objects.equals(this.ctx.client().world().dimension(), this.area.dimension());
	}

	@Override
	public long revision() {
		return this.area.revision();
	}

	@Override
	public void build(MeshBuilder mesh) {
		BlockPos centre = this.area.centre();
		int radius = this.area.radius();
		mesh.box(centre.x() - radius, centre.y() - radius, centre.z() - radius, centre.x() + radius + 1, centre.y() + radius + 1, centre.z() + radius + 1, COLOUR, WIDTH);
		mesh.billboard(new Position(centre.x() + 0.5, centre.y() + radius + 1.5, centre.z() + 0.5), this.ctx.tr("area.label", radius * 2 + 1), COLOUR | 0xFF000000, BACKGROUND, SCALE);
	}
}
