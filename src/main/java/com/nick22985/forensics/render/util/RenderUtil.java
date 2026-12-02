package com.nick22985.forensics.render.util;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.render.Segment;
import com.nick22985.lib.platform.BlockPos;
import com.nick22985.lib.platform.Position;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class RenderUtil {
	public static final int CHUNK = 16;

	private RenderUtil() {
	}

	public static Position centre(BlockPos pos) {
		return new Position(pos.x() + 0.5, pos.y() + 0.5, pos.z() + 0.5);
	}

	public static double distanceSquared(Position a, Position b) {
		double dx = a.x() - b.x();
		double dy = a.y() - b.y();
		double dz = a.z() - b.z();
		return dx * dx + dy * dy + dz * dz;
	}

	public static int chunk(double coordinate) {
		return (int) Math.floor(coordinate) >> 4;
	}

	public static int chunkRadius(double distance) {
		return (int) Math.ceil(distance / CHUNK);
	}

	public static List<Edit> cull(Collection<Edit> edits, Position camera, double maxDistance, int max, Predicate<Edit> keep) {
		double range = maxDistance * maxDistance;
		List<Edit> out = new ArrayList<>();
		for (Edit edit : edits) {
			if (keep.test(edit) && distanceSquared(centre(edit.pos()), camera) <= range) {
				out.add(edit);
			}
		}
		if (out.size() > max) {
			out.sort(Comparator.comparingDouble(edit -> distanceSquared(centre(edit.pos()), camera)));
			out = new ArrayList<>(out.subList(0, max));
		}
		out.sort(Comparator.comparing(Edit::time));
		return out;
	}

	public static List<Segment> path(List<Position> points, double minLength) {
		List<Segment> out = new ArrayList<>();
		if (points.isEmpty()) {
			return out;
		}
		double min = minLength * minLength;
		Position from = points.get(0);
		for (int i = 1; i < points.size(); i++) {
			Position to = points.get(i);
			double length = distanceSquared(from, to);
			if (length > 0 && length >= min) {
				out.add(new Segment(from, to));
				from = to;
			}
		}
		return out;
	}

	public static List<Position> arrow(Segment segment, double size) {
		double length = segment.length();
		if (length == 0) {
			return List.of();
		}
		double dx = (segment.to().x() - segment.from().x()) / length;
		double dy = (segment.to().y() - segment.from().y()) / length;
		double dz = (segment.to().z() - segment.from().z()) / length;
		double px = -dz;
		double py = 0;
		double pz = dx;
		double flat = Math.sqrt(px * px + pz * pz);
		if (flat < 1.0E-6) {
			px = 1;
			pz = 0;
		} else {
			px /= flat;
			pz /= flat;
		}
		Position middle = segment.middle();
		Position tip = new Position(middle.x() + dx * size / 2, middle.y() + dy * size / 2, middle.z() + dz * size / 2);
		double bx = tip.x() - dx * size;
		double by = tip.y() - dy * size;
		double bz = tip.z() - dz * size;
		double half = size / 2;
		return List.of(tip, new Position(bx + px * half, by + py * half, bz + pz * half), new Position(bx - px * half, by - py * half, bz - pz * half));
	}
}
