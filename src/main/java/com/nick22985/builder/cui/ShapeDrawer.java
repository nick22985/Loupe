package com.nick22985.builder.cui;

import com.nick22985.lib.platform.Position;
import com.nick22985.lib.render.MeshBuilder;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class ShapeDrawer {
	private static final float EDGE_WIDTH = 2.5F;
	private static final float POINT_WIDTH = 2.0F;
	private static final float GRID_WIDTH = 1.0F;
	private static final double EDGE_INSET = 0.02;
	private static final double POINT_INSET = 0.03;
	private static final int MAX_GRID_LINES = 128;
	private static final int MIN_SEGMENTS = 24;
	private static final int MAX_SEGMENTS = 256;
	private final MeshBuilder mesh;
	private final Palette palette;
	private final boolean grid;

	public ShapeDrawer(MeshBuilder mesh, Palette palette, boolean grid) {
		this.mesh = mesh;
		this.palette = palette;
		this.grid = grid;
	}

	public void draw(Region region) {
		switch (region.shape()) {
			case CUBOID -> this.cuboid(region);
			case POLYGON -> this.polygon(region);
			case CYLINDER -> this.cylinder(region);
			case ELLIPSOID -> this.ellipsoid(region);
			case POLYHEDRON -> this.polyhedron(region);
		}
	}

	private void cuboid(Region region) {
		Position first = region.points().get(0);
		Position second = region.points().get(1);
		if (first != null) {
			this.block(first, this.palette.first());
		}
		if (second != null) {
			this.block(second, this.palette.second());
		}
		if (first == null || second == null) {
			return;
		}
		double x1 = Math.min(first.x(), second.x()) - EDGE_INSET;
		double y1 = Math.min(first.y(), second.y()) - EDGE_INSET;
		double z1 = Math.min(first.z(), second.z()) - EDGE_INSET;
		double x2 = Math.max(first.x(), second.x()) + 1 + EDGE_INSET;
		double y2 = Math.max(first.y(), second.y()) + 1 + EDGE_INSET;
		double z2 = Math.max(first.z(), second.z()) + 1 + EDGE_INSET;
		this.mesh.box(x1, y1, z1, x2, y2, z2, this.palette.edge(), EDGE_WIDTH);
		if (!this.grid) {
			return;
		}
		int colour = this.palette.grid();
		for (double x : this.steps(x1, x2, region.gridSpacing())) {
			this.mesh.line(x, y1, z1, x, y1, z2, colour, GRID_WIDTH);
			this.mesh.line(x, y2, z1, x, y2, z2, colour, GRID_WIDTH);
			this.mesh.line(x, y1, z1, x, y2, z1, colour, GRID_WIDTH);
			this.mesh.line(x, y1, z2, x, y2, z2, colour, GRID_WIDTH);
		}
		for (double y : this.steps(y1, y2, region.gridSpacing())) {
			this.mesh.line(x1, y, z1, x2, y, z1, colour, GRID_WIDTH);
			this.mesh.line(x1, y, z2, x2, y, z2, colour, GRID_WIDTH);
			this.mesh.line(x1, y, z1, x1, y, z2, colour, GRID_WIDTH);
			this.mesh.line(x2, y, z1, x2, y, z2, colour, GRID_WIDTH);
		}
		for (double z : this.steps(z1, z2, region.gridSpacing())) {
			this.mesh.line(x1, y1, z, x2, y1, z, colour, GRID_WIDTH);
			this.mesh.line(x1, y2, z, x2, y2, z, colour, GRID_WIDTH);
			this.mesh.line(x1, y1, z, x1, y2, z, colour, GRID_WIDTH);
			this.mesh.line(x2, y1, z, x2, y2, z, colour, GRID_WIDTH);
		}
	}

	private void polygon(Region region) {
		List<Position> points = new ArrayList<>(region.points().values());
		if (points.isEmpty()) {
			return;
		}
		double bottom = region.minY() - EDGE_INSET;
		double top = region.maxY() + 1 + EDGE_INSET;
		for (Position point : points) {
			this.mesh.box(point.x() - POINT_INSET, bottom - POINT_INSET, point.z() - POINT_INSET, point.x() + 1 + POINT_INSET, top + POINT_INSET, point.z() + 1 + POINT_INSET, this.palette.first(), POINT_WIDTH);
		}
		this.outline(points, bottom, this.palette.edge(), EDGE_WIDTH);
		this.outline(points, top, this.palette.edge(), EDGE_WIDTH);
		if (this.grid && points.size() > 1) {
			for (double y : this.steps(bottom, top, region.gridSpacing())) {
				this.outline(points, y, this.palette.grid(), GRID_WIDTH);
			}
		}
	}

	private void outline(List<Position> points, double y, int colour, float width) {
		for (int i = 0; i < points.size(); i++) {
			Position a = points.get(i);
			Position b = points.get((i + 1) % points.size());
			this.mesh.line(a.x() + 0.5, y, a.z() + 0.5, b.x() + 0.5, y, b.z() + 0.5, colour, width);
		}
	}

	private void cylinder(Region region) {
		Position centre = region.centre();
		if (centre == null) {
			return;
		}
		this.block(centre, this.palette.first());
		Position radii = region.radii();
		if (radii == null || radii.x() <= 0 && radii.z() <= 0 || !region.hasBounds()) {
			return;
		}
		double cx = centre.x() + 0.5;
		double cz = centre.z() + 0.5;
		double bottom = region.minY();
		double top = region.maxY() + 1;
		this.ellipse(cx, bottom, cz, radii.x(), 0, 0, 0, 0, radii.z(), this.palette.edge(), EDGE_WIDTH);
		this.ellipse(cx, top, cz, radii.x(), 0, 0, 0, 0, radii.z(), this.palette.edge(), EDGE_WIDTH);
		if (!this.grid) {
			return;
		}
		for (double y : this.steps(bottom, top, region.gridSpacing())) {
			this.ellipse(cx, y, cz, radii.x(), 0, 0, 0, 0, radii.z(), this.palette.grid(), GRID_WIDTH);
		}
		int columns = Math.min(MAX_GRID_LINES, Math.max(8, (int) Math.ceil(Math.PI * (radii.x() + radii.z()) / Math.max(1, region.gridSpacing()))));
		for (int i = 0; i < columns; i++) {
			double angle = Math.PI * 2 * i / columns;
			double x = cx + radii.x() * Math.cos(angle);
			double z = cz + radii.z() * Math.sin(angle);
			this.mesh.line(x, bottom, z, x, top, z, this.palette.grid(), GRID_WIDTH);
		}
	}

	private void ellipsoid(Region region) {
		Position centre = region.centre();
		if (centre == null) {
			return;
		}
		this.block(centre, this.palette.first());
		Position radii = region.radii();
		if (radii == null || radii.x() <= 0 && radii.y() <= 0 && radii.z() <= 0) {
			return;
		}
		double cx = centre.x() + 0.5;
		double cy = centre.y() + 0.5;
		double cz = centre.z() + 0.5;
		this.ellipse(cx, cy, cz, radii.x(), 0, 0, 0, 0, radii.z(), this.palette.edge(), EDGE_WIDTH);
		this.ellipse(cx, cy, cz, radii.x(), 0, 0, 0, radii.y(), 0, this.palette.edge(), EDGE_WIDTH);
		this.ellipse(cx, cy, cz, 0, 0, radii.z(), 0, radii.y(), 0, this.palette.edge(), EDGE_WIDTH);
		if (!this.grid || radii.y() <= 0) {
			return;
		}
		for (double y : this.steps(cy - radii.y(), cy + radii.y(), region.gridSpacing())) {
			double scale = Math.sqrt(Math.max(0, 1 - Math.pow((y - cy) / radii.y(), 2)));
			this.ellipse(cx, y, cz, radii.x() * scale, 0, 0, 0, 0, radii.z() * scale, this.palette.grid(), GRID_WIDTH);
		}
	}

	private void polyhedron(Region region) {
		for (Position vertex : region.points().values()) {
			this.block(vertex, this.palette.first());
		}
		for (int[] face : region.faces()) {
			for (int i = 0; i < face.length; i++) {
				Position a = region.points().get(face[i]);
				Position b = region.points().get(face[(i + 1) % face.length]);
				if (a != null && b != null) {
					this.mesh.line(a.x() + 0.5, a.y() + 0.5, a.z() + 0.5, b.x() + 0.5, b.y() + 0.5, b.z() + 0.5, this.palette.edge(), EDGE_WIDTH);
				}
			}
		}
	}

	private void block(Position position, int colour) {
		double x = Math.floor(position.x());
		double y = Math.floor(position.y());
		double z = Math.floor(position.z());
		this.mesh.box(x - POINT_INSET, y - POINT_INSET, z - POINT_INSET, x + 1 + POINT_INSET, y + 1 + POINT_INSET, z + 1 + POINT_INSET, colour, POINT_WIDTH);
	}

	private void ellipse(double cx, double cy, double cz, double ax, double ay, double az, double bx, double by, double bz, int colour, float width) {
		double reach = Math.max(Math.sqrt(ax * ax + ay * ay + az * az), Math.sqrt(bx * bx + by * by + bz * bz));
		int segments = Math.max(MIN_SEGMENTS, Math.min(MAX_SEGMENTS, (int) Math.ceil(reach * Math.PI)));
		double px = cx + ax;
		double py = cy + ay;
		double pz = cz + az;
		for (int i = 1; i <= segments; i++) {
			double angle = Math.PI * 2 * i / segments;
			double cos = Math.cos(angle);
			double sin = Math.sin(angle);
			double x = cx + ax * cos + bx * sin;
			double y = cy + ay * cos + by * sin;
			double z = cz + az * cos + bz * sin;
			this.mesh.line(px, py, pz, x, y, z, colour, width);
			px = x;
			py = y;
			pz = z;
		}
	}

	private List<Double> steps(double from, double to, double spacing) {
		double step = Math.max(spacing > 0 ? spacing : 1, Math.ceil((to - from) / MAX_GRID_LINES));
		List<Double> out = new ArrayList<>();
		for (double at = Math.floor(from) + step; at < to - EDGE_INSET * 2; at += step) {
			if (at > from + EDGE_INSET * 2) {
				out.add(at);
			}
		}
		return out;
	}
}
