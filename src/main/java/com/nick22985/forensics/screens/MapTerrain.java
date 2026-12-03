package com.nick22985.forensics.screens;

import com.nick22985.lib.platform.SurfaceColumn;
import com.nick22985.lib.ui.Canvas;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * @author nick22985 Created on 12/3/26 for NBT-Editor
 */
public final class MapTerrain {
	private static final long REFRESH_MS = 3000;
	private static final int CELL_BUDGET = 6000;
	private static final double MIN_CELL_PX = 2;
	private static final int HIGHER = 255;
	private static final int LEVEL = 220;
	private static final int LOWER = 180;
	private final Map<Long, SurfaceColumn> columns = new HashMap<>();
	private BiFunction<Integer, Integer, SurfaceColumn> source = (x, z) -> null;
	private long sampled;
	private int step;

	public void source(BiFunction<Integer, Integer, SurfaceColumn> source) {
		this.source = source;
		this.columns.clear();
	}

	public SurfaceColumn at(int x, int z) {
		return this.source.apply(x, z);
	}

	public void render(Canvas canvas, int x, int y, int width, int height, double centreX, double centreZ, double scale) {
		double minPx = Math.max(MIN_CELL_PX, Math.sqrt((double) width * height / CELL_BUDGET));
		int step = 1;
		while (step * scale < minPx) {
			step *= 2;
		}
		long now = System.currentTimeMillis();
		if (step != this.step || now - this.sampled > REFRESH_MS) {
			this.columns.clear();
			this.step = step;
			this.sampled = now;
		}
		double left = centreX - width / 2.0 / scale;
		double top = centreZ - height / 2.0 / scale;
		int fromX = Math.floorDiv((int) Math.floor(left), step);
		int toX = Math.floorDiv((int) Math.floor(left + width / scale), step);
		int fromZ = Math.floorDiv((int) Math.floor(top), step);
		int toZ = Math.floorDiv((int) Math.floor(top + height / scale), step);
		double originX = x + width / 2.0 - centreX * scale;
		double originY = y + height / 2.0 - centreZ * scale;
		for (int cz = fromZ; cz <= toZ; cz++) {
			int y1 = (int) Math.floor(originY + (double) cz * step * scale);
			int y2 = (int) Math.floor(originY + (double) (cz + 1) * step * scale);
			int runStart = fromX;
			int runColour = 0;
			for (int cx = fromX; cx <= toX + 1; cx++) {
				int colour = cx <= toX ? this.shaded(cx, cz) : 0;
				if (colour == runColour) {
					continue;
				}
				if (runColour != 0) {
					canvas.fill((int) Math.floor(originX + (double) runStart * step * scale), y1, (int) Math.floor(originX + (double) cx * step * scale), y2, runColour);
				}
				runStart = cx;
				runColour = colour;
			}
		}
	}

	private int shaded(int cx, int cz) {
		SurfaceColumn column = this.column(cx, cz);
		if (column == null) {
			return 0;
		}
		SurfaceColumn north = this.column(cx, cz - 1);
		int shade = north == null || north.y() == column.y() ? LEVEL : column.y() > north.y() ? HIGHER : LOWER;
		int colour = column.colour();
		int r = (colour >> 16 & 0xFF) * shade / 255;
		int g = (colour >> 8 & 0xFF) * shade / 255;
		int b = (colour & 0xFF) * shade / 255;
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	private SurfaceColumn column(int cx, int cz) {
		long key = (long) cx << 32 | cz & 0xFFFFFFFFL;
		if (this.columns.containsKey(key)) {
			return this.columns.get(key);
		}
		SurfaceColumn column = this.source.apply(cx * this.step, cz * this.step);
		this.columns.put(key, column);
		return column;
	}
}
