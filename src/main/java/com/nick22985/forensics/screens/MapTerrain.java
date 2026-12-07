package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.SessionKey;
import com.nick22985.lib.platform.SurfaceColumn;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.PixelImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;

/**
 * @author nick22985 Created on 12/3/26 for NBT-Editor
 */
public final class MapTerrain {
	private static final long REFRESH_MS = 3000;
	private static final long FRAME_BUDGET_NS = 4_000_000L;
	private static final int TILE = 64;
	private static final int MAX_TILES = 1024;
	private static final double MIN_CELL_PX = 0.5;
	private static final int HIGHER = 255;
	private static final int LEVEL = 220;
	private static final int LOWER = 180;
	private final Map<MapTileKey, MapTile> tiles = new LinkedHashMap<>(64, 0.75F, true);
	private BiFunction<Integer, Integer, SurfaceColumn> source = (x, z) -> null;
	private SessionKey world;

	public void source(BiFunction<Integer, Integer, SurfaceColumn> source) {
		this.source = source;
		this.clear();
	}

	public void world(SessionKey world) {
		if (!Objects.equals(world, this.world)) {
			this.world = world;
			this.clear();
		}
	}

	public void clear() {
		for (MapTile tile : this.tiles.values()) {
			tile.close();
		}
		this.tiles.clear();
	}

	public SurfaceColumn at(int x, int z) {
		return this.source.apply(x, z);
	}

	public void render(Canvas canvas, int x, int y, int width, int height, double centreX, double centreZ, double scale) {
		int step = 1;
		while (step * scale < MIN_CELL_PX) {
			step *= 2;
		}
		int current = step;
		double span = (double) TILE * step;
		double left = centreX - width / 2.0 / scale;
		double top = centreZ - height / 2.0 / scale;
		double right = left + width / scale;
		double bottom = top + height / scale;
		this.sample(step, (int) Math.floor(left / span), (int) Math.floor(right / span), (int) Math.floor(top / span), (int) Math.floor(bottom / span), centreX / span, centreZ / span);
		List<MapTile> shown = new ArrayList<>();
		for (MapTile tile : this.tiles.values()) {
			MapTileKey key = tile.key();
			double size = (double) TILE * key.step();
			if (tile.image() != null && (key.tileX() + 1) * size > left && key.tileX() * size < right && (key.tileZ() + 1) * size > top && key.tileZ() * size < bottom) {
				shown.add(tile);
			}
		}
		shown.sort(Comparator.comparingInt(tile -> tile.key().step() == current ? Integer.MAX_VALUE : -tile.key().step()));
		double originX = x + width / 2.0 - centreX * scale;
		double originY = y + height / 2.0 - centreZ * scale;
		for (MapTile tile : shown) {
			MapTileKey key = tile.key();
			double size = (double) TILE * key.step() * scale;
			int x1 = (int) Math.floor(originX + key.tileX() * size);
			int y1 = (int) Math.floor(originY + key.tileZ() * size);
			int x2 = (int) Math.floor(originX + (key.tileX() + 1) * size);
			int y2 = (int) Math.floor(originY + (key.tileZ() + 1) * size);
			canvas.image(tile.image(), x1, y1, x2, y2);
		}
	}

	private void sample(int step, int fromX, int toX, int fromZ, int toZ, double centreX, double centreZ) {
		long now = System.currentTimeMillis();
		long deadline = System.nanoTime() + FRAME_BUDGET_NS;
		List<MapTileKey> missing = new ArrayList<>();
		List<MapTile> stale = new ArrayList<>();
		for (int tz = fromZ; tz <= toZ; tz++) {
			for (int tx = fromX; tx <= toX; tx++) {
				MapTileKey key = new MapTileKey(step, tx, tz);
				MapTile tile = this.tiles.get(key);
				if (tile == null) {
					missing.add(key);
				} else if (now - tile.sampled() > REFRESH_MS) {
					stale.add(tile);
				}
			}
		}
		missing.sort(Comparator.comparingDouble(key -> Math.hypot(key.tileX() + 0.5 - centreX, key.tileZ() + 0.5 - centreZ)));
		for (MapTileKey key : missing) {
			if (System.nanoTime() > deadline) {
				return;
			}
			MapTile tile = new MapTile(key);
			tile.update(this.paint(key, null), now);
			this.tiles.put(key, tile);
			this.evict();
		}
		stale.sort(Comparator.comparingLong(MapTile::sampled));
		for (MapTile tile : stale) {
			if (System.nanoTime() > deadline) {
				return;
			}
			tile.update(this.paint(tile.key(), tile.image()), now);
		}
	}

	private void evict() {
		Iterator<MapTile> eldest = this.tiles.values().iterator();
		while (this.tiles.size() > MAX_TILES && eldest.hasNext()) {
			eldest.next().close();
			eldest.remove();
		}
	}

	private PixelImage paint(MapTileKey key, PixelImage reuse) {
		int step = key.step();
		int baseX = key.tileX() * TILE;
		int baseZ = key.tileZ() * TILE;
		SurfaceColumn[] north = new SurfaceColumn[TILE];
		for (int i = 0; i < TILE; i++) {
			north[i] = this.source.apply((baseX + i) * step, (baseZ - 1) * step);
		}
		PixelImage image = reuse;
		boolean any = false;
		for (int row = 0; row < TILE; row++) {
			for (int i = 0; i < TILE; i++) {
				SurfaceColumn column = this.source.apply((baseX + i) * step, (baseZ + row) * step);
				int colour = this.shaded(column, north[i]);
				north[i] = column;
				if (colour != 0) {
					any = true;
					if (image == null) {
						image = new PixelImage(TILE, TILE);
					}
				}
				if (image != null) {
					image.pixel(i, row, colour);
				}
			}
		}
		if (!any) {
			return null;
		}
		image.changed();
		return image;
	}

	private int shaded(SurfaceColumn column, SurfaceColumn north) {
		if (column == null) {
			return 0;
		}
		int shade = north == null || north.y() == column.y() ? LEVEL : column.y() > north.y() ? HIGHER : LOWER;
		int colour = column.colour();
		int r = (colour >> 16 & 0xFF) * shade / 255;
		int g = (colour >> 8 & 0xFF) * shade / 255;
		int b = (colour & 0xFF) * shade / 255;
		return 0xFF000000 | r << 16 | g << 8 | b;
	}
}
