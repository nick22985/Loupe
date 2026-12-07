package com.nick22985.builder.cui;

import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.Position;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class SizeProbe {
	private static final String COMMAND = "//size";
	private static final int TIMEOUT_TICKS = 60;
	private static final String NUMBER = "(-?\\d+(?:\\.\\d+)?)";
	private static final String POSITION = "\\(" + NUMBER + ", ?" + NUMBER + ", ?" + NUMBER + "\\)";
	private static final String PREFIX = "^(?:\\(FAWE\\) |\\[[^\\]<>]{1,24}] )?";
	private static final Pattern TYPE = Pattern.compile(PREFIX + "Type: (.+)$");
	private static final Pattern FIRST = Pattern.compile(PREFIX + "Position 1: " + POSITION);
	private static final Pattern SECOND = Pattern.compile(PREFIX + "Position 2: " + POSITION);
	private static final Pattern CENTRE = Pattern.compile(PREFIX + "Center: " + POSITION);
	private static final Pattern CYLINDER_RADIUS = Pattern.compile(PREFIX + "Radius: \\(" + NUMBER + ", ?" + NUMBER + "\\)");
	private static final Pattern RADII = Pattern.compile(PREFIX + "X/Y/Z radius: " + POSITION);
	private static final Pattern SIZE = Pattern.compile(PREFIX + "Size: " + POSITION);
	private static final Pattern OTHER = Pattern.compile(PREFIX + "(?:# points|Vertices|Triangles|Cuboid distance): ");
	private static final Pattern END = Pattern.compile(PREFIX + "# of blocks: ");
	private static final Pattern MISSING = Pattern.compile(PREFIX + "Make a region selection first");
	private final ModuleContext ctx;
	private final CuiSettings settings;
	private final Selections selections;
	private int pending;
	private boolean stale;
	private boolean manual;
	private boolean answered;
	private boolean unsupported;
	private Shape shape;
	private Position first;
	private Position second;
	private Position centre;
	private Position radii;
	private Position size;

	public SizeProbe(ModuleContext ctx, CuiSettings settings, Selections selections) {
		this.ctx = ctx;
		this.settings = settings;
		this.selections = selections;
	}

	public void register() {
		this.ctx.hooks().on(CoreHooks.CLIENT_TICK, event -> this.tick());
		this.ctx.hooks().on(CoreHooks.WORLD_LEAVE, event -> this.reset());
	}

	public void request() {
		if (this.settings.autoSize() && !this.unsupported) {
			this.send(false);
		}
	}

	public void sync() {
		this.unsupported = false;
		this.send(true);
	}

	public boolean accept(String line) {
		if (this.pending == 0) {
			return false;
		}
		Matcher m;
		if ((m = TYPE.matcher(line)).find()) {
			this.shape = this.shape(m.group(1));
		} else if ((m = FIRST.matcher(line)).find()) {
			this.first = this.position(m);
		} else if ((m = SECOND.matcher(line)).find()) {
			this.second = this.position(m);
		} else if ((m = CENTRE.matcher(line)).find()) {
			this.centre = this.position(m);
		} else if ((m = CYLINDER_RADIUS.matcher(line)).find()) {
			this.radii = new Position(Double.parseDouble(m.group(1)), 0, Double.parseDouble(m.group(2)));
		} else if ((m = RADII.matcher(line)).find()) {
			this.radii = this.position(m);
		} else if ((m = SIZE.matcher(line)).find()) {
			this.size = this.position(m);
		} else if (END.matcher(line).find()) {
			this.apply();
			this.finish(true);
		} else if (MISSING.matcher(line).find()) {
			this.selections.clearMain();
			this.finish(true);
		} else if (!OTHER.matcher(line).find()) {
			return false;
		}
		this.answered = true;
		return true;
	}

	private void send(boolean manual) {
		this.manual |= manual;
		if (this.pending > 0) {
			this.stale = true;
			return;
		}
		this.shape = null;
		this.first = null;
		this.second = null;
		this.centre = null;
		this.radii = null;
		this.size = null;
		this.answered = false;
		this.pending = TIMEOUT_TICKS;
		this.ctx.client().commands().send(COMMAND);
	}

	private void tick() {
		if (this.pending > 0 && --this.pending == 0) {
			this.unsupported |= !this.answered;
			this.finish(this.answered);
		}
	}

	private void finish(boolean answered) {
		this.pending = 0;
		if (this.stale) {
			this.stale = false;
			this.send(false);
			return;
		}
		if (this.manual) {
			this.manual = false;
			this.ctx.client().chat().message(this.ctx.tr(answered ? "synced" : "sync.failed"));
		}
	}

	private void reset() {
		this.pending = 0;
		this.stale = false;
		this.manual = false;
		this.unsupported = false;
	}

	private void apply() {
		if (this.shape == null) {
			return;
		}
		Region region = this.selections.mainOf(this.shape);
		switch (this.shape) {
			case CUBOID -> {
				if (this.first != null && this.second != null) {
					region.point(0, this.first);
					region.point(1, this.second);
				}
			}
			case CYLINDER -> {
				if (this.centre != null && this.radii != null) {
					region.centre(this.centre);
					region.radii(this.radii);
				}
				if (this.centre != null && this.size != null) {
					int height = (int) Math.round(this.size.y());
					int minY = (int) Math.floor(this.centre.y()) - (height - 1) / 2;
					region.bounds(minY, minY + height - 1);
				}
			}
			case ELLIPSOID -> {
				if (this.centre != null && this.radii != null) {
					region.centre(this.centre);
					region.radii(this.radii);
				}
			}
			default -> {
			}
		}
		this.selections.dimension(this.ctx.client().world().dimension());
		this.selections.touch();
	}

	private Shape shape(String type) {
		String name = type.toLowerCase(Locale.ROOT);
		if (name.contains("polygon")) {
			return Shape.POLYGON;
		}
		if (name.contains("cylinder")) {
			return Shape.CYLINDER;
		}
		if (name.contains("ellipsoid") || name.contains("sphere")) {
			return Shape.ELLIPSOID;
		}
		if (name.contains("polyhedron")) {
			return Shape.POLYHEDRON;
		}
		return name.contains("cuboid") ? Shape.CUBOID : null;
	}

	private Position position(Matcher m) {
		return new Position(Double.parseDouble(m.group(1)), Double.parseDouble(m.group(2)), Double.parseDouble(m.group(3)));
	}
}
