package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.util.EditTextUtil;
import com.nick22985.lib.platform.Position;
import com.nick22985.lib.platform.SurfaceColumn;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.MouseButton;
import com.nick22985.lib.ui.MouseInput;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.Widget;
import com.nick22985.lib.util.DrawUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class MapView extends Widget {
	public static final double MIN_SCALE = 0.125;
	public static final double MAX_SCALE = 24;
	private static final double ZOOM_STEP = 1.25;
	private static final int PICK_RADIUS = 4;
	private static final int GRID_MIN_PX = 24;
	private static final int CHUNK = 16;
	private static final int BACKGROUND = 0xFF101418;
	private static final int GRID = 0x30FFFFFF;
	private static final int AXIS = 0x60FFFFFF;
	private static final int SELECTED = 0xFFFFFFFF;
	private static final int PLAYER = 0xFFFFFF55;
	private static final int FIT_PADDING = 12;
	private static final int EDGE = 0xC0000000;
	private final MapTerrain terrain = new MapTerrain();
	private boolean showTerrain;
	private BiFunction<Integer, Integer, List<Text>> describePlace = (x, z) -> List.of(Text.literal(x + ", " + z));
	private Supplier<List<Edit>> edits = List::of;
	private Supplier<Edit> selected = () -> null;
	private Supplier<Position> player = () -> null;
	private Function<Edit, Integer> colour = edit -> 0xFF000000 | EditTextUtil.colour(edit.action());
	private Function<Edit, List<Text>> describe = edit -> List.of(Text.literal(EditTextUtil.coords(edit.pos())));
	private Consumer<Edit> onSelect = edit -> {
	};
	private Consumer<Edit> onTeleport = edit -> {
	};
	private Runnable onView = () -> {
	};
	private double centreX;
	private double centreZ;
	private double scale = 2;
	private boolean fitted;
	private boolean dragging;

	public MapView edits(Supplier<List<Edit>> edits) {
		this.edits = edits;
		return this;
	}

	public MapView selected(Supplier<Edit> selected) {
		this.selected = selected;
		return this;
	}

	public MapView player(Supplier<Position> player) {
		this.player = player;
		return this;
	}

	public MapView colour(Function<Edit, Integer> colour) {
		this.colour = colour;
		return this;
	}

	public MapView describe(Function<Edit, List<Text>> describe) {
		this.describe = describe;
		return this;
	}

	public MapView onSelect(Consumer<Edit> onSelect) {
		this.onSelect = onSelect;
		return this;
	}

	public MapView onTeleport(Consumer<Edit> onTeleport) {
		this.onTeleport = onTeleport;
		return this;
	}

	public MapView terrain(BiFunction<Integer, Integer, SurfaceColumn> source) {
		this.terrain.source(source);
		return this;
	}

	public MapView showTerrain(boolean showTerrain) {
		this.showTerrain = showTerrain;
		return this;
	}

	public MapView describePlace(BiFunction<Integer, Integer, List<Text>> describePlace) {
		this.describePlace = describePlace;
		return this;
	}

	public SurfaceColumn ground(int x, int z) {
		return this.terrain.at(x, z);
	}

	public MapView onView(Runnable onView) {
		this.onView = onView;
		return this;
	}

	public double scale() {
		return this.scale;
	}

	public double centreX() {
		return this.centreX;
	}

	public double centreZ() {
		return this.centreZ;
	}

	public MapView view(double centreX, double centreZ, double scale) {
		this.centreX = centreX;
		this.centreZ = centreZ;
		this.scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale));
		this.fitted = true;
		this.onView.run();
		return this;
	}

	public boolean fitted() {
		return this.fitted;
	}

	public void fit() {
		List<Edit> all = this.edits.get();
		if (all.isEmpty()) {
			Position at = this.player.get();
			if (at != null) {
				this.view(at.x(), at.z(), this.scale);
			}
			return;
		}
		int minX = Integer.MAX_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxZ = Integer.MIN_VALUE;
		for (Edit edit : all) {
			minX = Math.min(minX, edit.pos().x());
			minZ = Math.min(minZ, edit.pos().z());
			maxX = Math.max(maxX, edit.pos().x());
			maxZ = Math.max(maxZ, edit.pos().z());
		}
		double spanX = maxX - minX + 1;
		double spanZ = maxZ - minZ + 1;
		double fit = Math.min((this.width - FIT_PADDING * 2) / spanX, (this.height - FIT_PADDING * 2) / spanZ);
		this.view(minX + spanX / 2, minZ + spanZ / 2, fit);
	}

	public void centre(double x, double z) {
		this.view(x, z, this.scale);
	}

	public void zoom(double factor) {
		this.view(this.centreX, this.centreZ, this.scale * factor);
	}

	private double screenX(double worldX) {
		return this.x + this.width / 2.0 + (worldX - this.centreX) * this.scale;
	}

	private double screenY(double worldZ) {
		return this.y + this.height / 2.0 + (worldZ - this.centreZ) * this.scale;
	}

	private double worldX(double screenX) {
		return this.centreX + (screenX - this.x - this.width / 2.0) / this.scale;
	}

	private double worldZ(double screenY) {
		return this.centreZ + (screenY - this.y - this.height / 2.0) / this.scale;
	}

	@Override
	public void render(Canvas canvas, int mouseX, int mouseY, float delta) {
		if (!this.fitted) {
			this.fit();
		}
		DrawUtil.rect(canvas, this.x, this.y, this.width, this.height, BACKGROUND);
		canvas.pushClip(this.x, this.y, this.width, this.height);
		if (this.showTerrain) {
			this.terrain.render(canvas, this.x, this.y, this.width, this.height, this.centreX, this.centreZ, this.scale);
		}
		this.grid(canvas);
		List<Edit> all = new ArrayList<>(this.edits.get());
		all.sort((a, b) -> Integer.compare(a.pos().y(), b.pos().y()));
		int size = Math.max(2, (int) Math.ceil(this.scale));
		for (Edit edit : all) {
			int sx = (int) Math.floor(this.screenX(edit.pos().x()));
			int sy = (int) Math.floor(this.screenY(edit.pos().z()));
			if (sx + size < this.x || sy + size < this.y || sx > this.right() || sy > this.bottom()) {
				continue;
			}
			if (this.showTerrain) {
				DrawUtil.rect(canvas, sx - 1, sy - 1, size + 2, size + 2, EDGE);
			}
			DrawUtil.rect(canvas, sx, sy, size, size, this.colour.apply(edit));
		}
		Edit chosen = this.selected.get();
		if (chosen != null) {
			int sx = (int) Math.floor(this.screenX(chosen.pos().x()));
			int sy = (int) Math.floor(this.screenY(chosen.pos().z()));
			DrawUtil.outline(canvas, sx - 2, sy - 2, size + 4, size + 4, SELECTED);
		}
		Position at = this.player.get();
		if (at != null) {
			int px = (int) Math.floor(this.screenX(at.x()));
			int py = (int) Math.floor(this.screenY(at.z()));
			DrawUtil.rect(canvas, px - 4, py, 9, 1, PLAYER);
			DrawUtil.rect(canvas, px, py - 4, 1, 9, PLAYER);
		}
		canvas.popClip();
		DrawUtil.outline(canvas, this.x, this.y, this.width, this.height, Theme.LINE);
	}

	private void grid(Canvas canvas) {
		int step = CHUNK;
		while (step * this.scale < GRID_MIN_PX) {
			step *= 2;
		}
		int fromX = (int) Math.floor(this.worldX(this.x) / step) * step;
		int toX = (int) Math.ceil(this.worldX(this.right()));
		for (int wx = fromX; wx <= toX; wx += step) {
			DrawUtil.rect(canvas, (int) Math.floor(this.screenX(wx)), this.y, 1, this.height, wx == 0 ? AXIS : GRID);
		}
		int fromZ = (int) Math.floor(this.worldZ(this.y) / step) * step;
		int toZ = (int) Math.ceil(this.worldZ(this.bottom()));
		for (int wz = fromZ; wz <= toZ; wz += step) {
			DrawUtil.rect(canvas, this.x, (int) Math.floor(this.screenY(wz)), this.width, 1, wz == 0 ? AXIS : GRID);
		}
	}

	public Edit editAt(double mouseX, double mouseY) {
		Edit best = null;
		double bestDistance = PICK_RADIUS * PICK_RADIUS + 1;
		int topY = Integer.MIN_VALUE;
		double half = Math.max(2, this.scale) / 2;
		for (Edit edit : this.edits.get()) {
			double dx = this.screenX(edit.pos().x()) + half - mouseX;
			double dy = this.screenY(edit.pos().z()) + half - mouseY;
			double distance = dx * dx + dy * dy;
			double reach = Math.max(PICK_RADIUS, half);
			if (distance > reach * reach) {
				continue;
			}
			if (best == null || distance < bestDistance - 1 || distance <= bestDistance + 1 && edit.pos().y() > topY) {
				best = edit;
				bestDistance = distance;
				topY = edit.pos().y();
			}
		}
		return best;
	}

	@Override
	public boolean mouseClicked(MouseInput input) {
		if (!this.contains(input.x(), input.y())) {
			return false;
		}
		if (input.button() == MouseButton.LEFT) {
			Edit edit = this.editAt(input.x(), input.y());
			if (edit != null) {
				if (input.doubleClick()) {
					this.onTeleport.accept(edit);
				} else {
					this.onSelect.accept(edit);
				}
				return true;
			}
		}
		this.dragging = true;
		return true;
	}

	@Override
	public boolean mouseDragged(MouseInput input, double deltaX, double deltaY) {
		if (!this.dragging) {
			return false;
		}
		this.centre(this.centreX - deltaX / this.scale, this.centreZ - deltaY / this.scale);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseInput input) {
		boolean was = this.dragging;
		this.dragging = false;
		return was;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
		if (!this.contains(mouseX, mouseY) || deltaY == 0) {
			return false;
		}
		double anchorX = this.worldX(mouseX);
		double anchorZ = this.worldZ(mouseY);
		double next = Math.max(MIN_SCALE, Math.min(MAX_SCALE, deltaY > 0 ? this.scale * ZOOM_STEP : this.scale / ZOOM_STEP));
		this.view(anchorX - (mouseX - this.x - this.width / 2.0) / next, anchorZ - (mouseY - this.y - this.height / 2.0) / next, next);
		return true;
	}

	@Override
	public List<Text> tooltip(int mouseX, int mouseY) {
		if (!this.contains(mouseX, mouseY)) {
			return null;
		}
		Edit edit = this.editAt(mouseX, mouseY);
		if (edit != null) {
			return this.describe.apply(edit);
		}
		return this.describePlace.apply((int) Math.floor(this.worldX(mouseX)), (int) Math.floor(this.worldZ(mouseY)));
	}
}
