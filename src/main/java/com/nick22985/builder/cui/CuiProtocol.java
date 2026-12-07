package com.nick22985.builder.cui;

import com.nick22985.lib.platform.Position;
import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class CuiProtocol {
	public static final String CHANNEL = "worldedit:cui";
	public static final String HANDSHAKE = "v|4";
	private static final Pattern SEPARATOR = Pattern.compile("\\|");
	private static final String MULTI = "+";
	private static final String LATCH = "~";
	private final Selections selections;

	public CuiProtocol(Selections selections) {
		this.selections = selections;
	}

	public void accept(String message) {
		boolean multi = message.startsWith(MULTI);
		String[] parts = SEPARATOR.split(multi ? message.substring(1) : message, -1);
		String[] args = Arrays.copyOfRange(parts, 1, parts.length);
		this.selections.protocol(true);
		try {
			this.dispatch(parts[0], args, multi);
		} catch (NumberFormatException | ArrayIndexOutOfBoundsException ignored) {
			return;
		}
		this.selections.touch();
	}

	private void dispatch(String key, String[] args, boolean multi) {
		if (key.equals("s")) {
			this.select(args, multi);
			return;
		}
		Region region = multi ? this.selections.active() : this.selections.main();
		if (region == null) {
			return;
		}
		switch (key) {
			case "p" -> this.point(region, args);
			case "p2" -> region.point(Integer.parseInt(args[0]), new Position(this.number(args[1]), 0, this.number(args[2])));
			case "e" -> this.ellipsoid(region, args);
			case "cyl" -> this.cylinder(region, args);
			case "mm" -> region.bounds(Integer.parseInt(args[0]), Integer.parseInt(args[1]));
			case "poly" -> region.face(Arrays.stream(args).mapToInt(Integer::parseInt).toArray());
			case "col" -> this.colours(region, args, multi);
			case "grid" -> this.grid(region, args, multi);
			default -> {
			}
		}
	}

	private void select(String[] args, boolean multi) {
		Shape shape = args.length == 0 ? null : Shape.from(args[0]);
		if (!multi) {
			if (shape == null) {
				this.selections.clearMain();
			} else {
				this.selections.main(shape);
			}
			return;
		}
		if (shape == null && args.length < 2) {
			this.selections.clearMulti();
			return;
		}
		this.selections.multi(args[1], shape);
	}

	private void point(Region region, String[] args) {
		if (LATCH.equals(args[1])) {
			return;
		}
		region.point(Integer.parseInt(args[0]), new Position(this.number(args[1]), this.number(args[2]), this.number(args[3])));
	}

	private void ellipsoid(Region region, String[] args) {
		Position position = new Position(this.number(args[1]), this.number(args[2]), this.number(args[3]));
		if (Integer.parseInt(args[0]) == 0) {
			region.centre(position);
		} else {
			region.radii(position);
		}
	}

	private void cylinder(Region region, String[] args) {
		region.centre(new Position(this.number(args[0]), this.number(args[1]), this.number(args[2])));
		region.radii(new Position(this.number(args[3]), 0, this.number(args[4])));
	}

	private void grid(Region region, String[] args, boolean multi) {
		if (multi) {
			region.gridSpacing(this.number(args[0]));
		}
	}

	private void colours(Region region, String[] args, boolean multi) {
		if (!multi) {
			return;
		}
		Palette palette = region.palette() == null ? Palette.UNSET : region.palette();
		for (int i = 0; i < args.length; i++) {
			Integer colour = this.colour(args[i]);
			if (colour != null) {
				palette = palette.with(i, colour);
			}
		}
		region.palette(palette);
	}

	private Integer colour(String value) {
		String hex = value.startsWith("#") ? value.substring(1) : value;
		try {
			if (hex.length() == 8) {
				long rgba = Long.parseLong(hex, 16);
				return (int) ((rgba & 0xFF) << 24 | rgba >>> 8);
			}
			if (hex.length() == 6) {
				return 0xCC000000 | Integer.parseInt(hex, 16);
			}
		} catch (NumberFormatException ignored) {
			return null;
		}
		return null;
	}

	private double number(String value) {
		return Double.parseDouble(value);
	}
}
