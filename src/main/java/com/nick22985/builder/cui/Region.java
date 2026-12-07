package com.nick22985.builder.cui;

import com.nick22985.lib.platform.Position;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class Region {
	private final Shape shape;
	private final Map<Integer, Position> points = new TreeMap<>();
	private final List<int[]> faces = new ArrayList<>();
	private Integer minY;
	private Integer maxY;
	private Position centre;
	private Position radii;
	private Palette palette;
	private double gridSpacing;

	public Region(Shape shape) {
		this.shape = shape;
	}

	public Shape shape() {
		return this.shape;
	}

	public Map<Integer, Position> points() {
		return this.points;
	}

	public List<int[]> faces() {
		return this.faces;
	}

	public void point(int id, Position position) {
		this.points.put(id, position);
	}

	public void addPoint(Position position) {
		this.points.put(this.points.size(), position);
	}

	public void encompass(Position position) {
		Position first = this.points.get(0);
		Position second = this.points.get(1);
		if (first == null || second == null) {
			this.points.put(first == null ? 0 : 1, position);
			return;
		}
		this.points.put(0, new Position(Math.min(first.x(), position.x()), Math.min(first.y(), position.y()), Math.min(first.z(), position.z())));
		this.points.put(1, new Position(Math.max(second.x(), position.x()), Math.max(second.y(), position.y()), Math.max(second.z(), position.z())));
	}

	public void face(int[] vertices) {
		this.faces.add(vertices);
	}

	public boolean hasBounds() {
		return this.minY != null && this.maxY != null;
	}

	public int minY() {
		return this.minY == null ? 0 : this.minY;
	}

	public int maxY() {
		return this.maxY == null ? 0 : this.maxY;
	}

	public void bounds(int minY, int maxY) {
		this.minY = Math.min(minY, maxY);
		this.maxY = Math.max(minY, maxY);
	}

	public void extendBounds(int y) {
		this.bounds(this.minY == null ? y : Math.min(this.minY, y), this.maxY == null ? y : Math.max(this.maxY, y));
	}

	public Position centre() {
		return this.centre;
	}

	public void centre(Position centre) {
		this.centre = centre;
	}

	public Position radii() {
		return this.radii;
	}

	public void radii(Position radii) {
		this.radii = radii;
	}

	public Palette palette() {
		return this.palette;
	}

	public void palette(Palette palette) {
		this.palette = palette;
	}

	public double gridSpacing() {
		return this.gridSpacing;
	}

	public void gridSpacing(double gridSpacing) {
		this.gridSpacing = gridSpacing;
	}

	public boolean empty() {
		return this.points.isEmpty() && this.centre == null;
	}
}
