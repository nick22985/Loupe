package com.nick22985.lib.render;

import com.nick22985.lib.platform.Position;
import com.nick22985.lib.text.Text;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class MeshBuilder {
	private final Map<Float, LineBatch> batches = new LinkedHashMap<>();
	private final List<Billboard> billboards = new ArrayList<>();
	private boolean anchored;
	private double originX;
	private double originY;
	private double originZ;

	public MeshBuilder line(Position a, Position b, int argb, float width) {
		return this.line(a.x(), a.y(), a.z(), b.x(), b.y(), b.z(), argb, width);
	}

	public MeshBuilder line(double ax, double ay, double az, double bx, double by, double bz, int argb, float width) {
		this.anchor(ax, ay, az);
		this.batch(width).add((float) (ax - this.originX), (float) (ay - this.originY), (float) (az - this.originZ), (float) (bx - this.originX), (float) (by - this.originY), (float) (bz - this.originZ), argb);
		return this;
	}

	public MeshBuilder box(Position min, Position max, int argb, float width) {
		return this.box(min.x(), min.y(), min.z(), max.x(), max.y(), max.z(), argb, width);
	}

	public MeshBuilder box(double x1, double y1, double z1, double x2, double y2, double z2, int argb, float width) {
		this.line(x1, y1, z1, x2, y1, z1, argb, width);
		this.line(x2, y1, z1, x2, y1, z2, argb, width);
		this.line(x2, y1, z2, x1, y1, z2, argb, width);
		this.line(x1, y1, z2, x1, y1, z1, argb, width);
		this.line(x1, y2, z1, x2, y2, z1, argb, width);
		this.line(x2, y2, z1, x2, y2, z2, argb, width);
		this.line(x2, y2, z2, x1, y2, z2, argb, width);
		this.line(x1, y2, z2, x1, y2, z1, argb, width);
		this.line(x1, y1, z1, x1, y2, z1, argb, width);
		this.line(x2, y1, z1, x2, y2, z1, argb, width);
		this.line(x2, y1, z2, x2, y2, z2, argb, width);
		return this.line(x1, y1, z2, x1, y2, z2, argb, width);
	}

	public MeshBuilder dashed(Position a, Position b, int argb, float width, double dash) {
		double dx = b.x() - a.x();
		double dy = b.y() - a.y();
		double dz = b.z() - a.z();
		double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (dash <= 0 || length <= dash) {
			return this.line(a, b, argb, width);
		}
		int segments = (int) Math.ceil(length / dash);
		for (int i = 0; i < segments; i += 2) {
			double from = i / (double) segments;
			double to = Math.min(1, (i + 1) / (double) segments);
			this.line(a.x() + dx * from, a.y() + dy * from, a.z() + dz * from, a.x() + dx * to, a.y() + dy * to, a.z() + dz * to, argb, width);
		}
		return this;
	}

	public MeshBuilder cross(Position centre, double size, int argb, float width) {
		double h = size / 2;
		this.line(centre.x() - h, centre.y(), centre.z(), centre.x() + h, centre.y(), centre.z(), argb, width);
		this.line(centre.x(), centre.y() - h, centre.z(), centre.x(), centre.y() + h, centre.z(), argb, width);
		return this.line(centre.x(), centre.y(), centre.z() - h, centre.x(), centre.y(), centre.z() + h, argb, width);
	}

	public MeshBuilder billboard(Position position, Text text, int foreground, int background, float scale) {
		this.billboards.add(new Billboard(position, text, foreground, background, scale));
		return this;
	}

	public Mesh build() {
		if (this.batches.isEmpty() && this.billboards.isEmpty()) {
			return Mesh.EMPTY;
		}
		return new Mesh(this.originX, this.originY, this.originZ, List.copyOf(this.batches.values()), List.copyOf(this.billboards));
	}

	private void anchor(double x, double y, double z) {
		if (!this.anchored) {
			this.anchored = true;
			this.originX = Math.floor(x);
			this.originY = Math.floor(y);
			this.originZ = Math.floor(z);
		}
	}

	private LineBatch batch(float width) {
		return this.batches.computeIfAbsent(width, LineBatch::new);
	}
}
