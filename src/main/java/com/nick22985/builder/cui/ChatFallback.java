package com.nick22985.builder.cui;

import com.nick22985.lib.hook.ChatKind;
import com.nick22985.lib.hook.ChatReceiveEvent;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.Position;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public final class ChatFallback {
	private static final String NUMBER = "(-?\\d+(?:\\.\\d+)?)";
	private static final String POSITION = "\\(" + NUMBER + ", ?" + NUMBER + ", ?" + NUMBER + "\\)";
	private static final String PREFIX = "^(?:\\(FAWE\\) |\\[[^\\]<>]{1,24}] )?";
	private static final Pattern FORMATTING = Pattern.compile("§.");
	private static final Pattern FIRST = Pattern.compile(PREFIX + "(?:First position|pos1) set to " + POSITION);
	private static final Pattern SECOND = Pattern.compile(PREFIX + "(?:Second position|pos2) set to " + POSITION);
	private static final Pattern STARTED = Pattern.compile(PREFIX + "Started selection at " + POSITION);
	private static final Pattern EXTENDED = Pattern.compile(PREFIX + "Extended selection to encompass " + POSITION);
	private static final Pattern POLYGON_START = Pattern.compile(PREFIX + "Starting a new polygon at " + POSITION);
	private static final Pattern POLYGON_POINT = Pattern.compile(PREFIX + "Added point #\\d+ at " + POSITION);
	private static final Pattern CYLINDER_START = Pattern.compile(PREFIX + "Starting a new cylindrical selection at " + POSITION);
	private static final Pattern CYLINDER_RADIUS = Pattern.compile(PREFIX + "Radius set to " + NUMBER + "/" + NUMBER + " blocks");
	private static final Pattern CENTRE = Pattern.compile(PREFIX + "Center position set to " + POSITION);
	private static final Pattern ELLIPSOID_RADIUS = Pattern.compile(PREFIX + "Radius set to " + POSITION);
	private static final Pattern SPHERE_RADIUS = Pattern.compile(PREFIX + "Radius set to " + NUMBER + "(?: \\(\\d+\\))?\\.?$");
	private static final Pattern VERTEX_START = Pattern.compile(PREFIX + "Started new selection with vertex " + POSITION);
	private static final Pattern VERTEX = Pattern.compile(PREFIX + "Added vertex " + POSITION + " to the selection");
	private static final Pattern CLEARED = Pattern.compile(PREFIX + "Selection cleared");
	private static final Pattern ADJUSTED = Pattern.compile(PREFIX + "(?:Region (?:expanded|contracted|shifted|outset|inset)|Chunks? selected)");
	private static final Map<Pattern, Shape> SELECTORS = Map.of(
		Pattern.compile(PREFIX + "Cuboid: left click for"), Shape.CUBOID,
		Pattern.compile(PREFIX + "2D polygon selector:"), Shape.POLYGON,
		Pattern.compile(PREFIX + "(?:Ellipsoid|Sphere) selector:"), Shape.ELLIPSOID,
		Pattern.compile(PREFIX + "Cylindrical selector:"), Shape.CYLINDER,
		Pattern.compile(PREFIX + "Convex polyhedral selector:"), Shape.POLYHEDRON);
	private final ModuleContext ctx;
	private final CuiSettings settings;
	private final Selections selections;
	private final SizeProbe probe;

	public ChatFallback(ModuleContext ctx, CuiSettings settings, Selections selections, SizeProbe probe) {
		this.ctx = ctx;
		this.settings = settings;
		this.selections = selections;
		this.probe = probe;
	}

	public void register() {
		this.ctx.hooks().on(CoreHooks.CHAT_RECEIVE, this::receive);
	}

	private void receive(ChatReceiveEvent event) {
		if (event.kind() != ChatKind.SYSTEM) {
			return;
		}
		String line = FORMATTING.matcher(event.original().plain()).replaceAll("").trim();
		if (this.probe.accept(line)) {
			event.cancel();
			return;
		}
		if (this.selections.protocol() || !this.settings.chatFallback()) {
			return;
		}
		if (this.parse(line)) {
			this.selections.dimension(this.ctx.client().world().dimension());
			this.selections.touch();
		}
	}

	private boolean parse(String line) {
		Matcher m;
		if ((m = FIRST.matcher(line)).find()) {
			this.selections.mainOf(Shape.CUBOID).point(0, this.position(m, 1));
		} else if ((m = SECOND.matcher(line)).find()) {
			this.selections.mainOf(Shape.CUBOID).point(1, this.position(m, 1));
		} else if ((m = STARTED.matcher(line)).find()) {
			Region region = this.selections.main(Shape.CUBOID);
			region.point(0, this.position(m, 1));
			region.point(1, this.position(m, 1));
		} else if ((m = EXTENDED.matcher(line)).find()) {
			this.selections.mainOf(Shape.CUBOID).encompass(this.position(m, 1));
		} else if ((m = POLYGON_START.matcher(line)).find()) {
			this.polygonPoint(this.selections.main(Shape.POLYGON), this.position(m, 1));
		} else if ((m = POLYGON_POINT.matcher(line)).find()) {
			this.polygonPoint(this.selections.mainOf(Shape.POLYGON), this.position(m, 1));
		} else if ((m = CYLINDER_START.matcher(line)).find()) {
			Region region = this.selections.main(Shape.CYLINDER);
			Position centre = this.position(m, 1);
			region.centre(centre);
			region.radii(new Position(0, 0, 0));
			region.bounds((int) Math.floor(centre.y()), (int) Math.floor(centre.y()));
		} else if ((m = CYLINDER_RADIUS.matcher(line)).find()) {
			this.selections.mainOf(Shape.CYLINDER).radii(new Position(this.number(m, 1), 0, this.number(m, 2)));
			this.probe.request();
		} else if ((m = CENTRE.matcher(line)).find()) {
			Region region = this.selections.main(Shape.ELLIPSOID);
			region.centre(this.position(m, 1));
			region.radii(new Position(0, 0, 0));
		} else if ((m = ELLIPSOID_RADIUS.matcher(line)).find()) {
			this.selections.mainOf(Shape.ELLIPSOID).radii(this.position(m, 1));
		} else if ((m = SPHERE_RADIUS.matcher(line)).find()) {
			double radius = this.number(m, 1);
			this.selections.mainOf(Shape.ELLIPSOID).radii(new Position(radius, radius, radius));
		} else if ((m = VERTEX_START.matcher(line)).find()) {
			this.selections.main(Shape.POLYHEDRON).addPoint(this.position(m, 1));
		} else if ((m = VERTEX.matcher(line)).find()) {
			this.selections.mainOf(Shape.POLYHEDRON).addPoint(this.position(m, 1));
		} else if (CLEARED.matcher(line).find()) {
			this.selections.clearMain();
		} else if (ADJUSTED.matcher(line).find()) {
			this.probe.request();
			return false;
		} else {
			return this.selector(line);
		}
		return true;
	}

	private boolean selector(String line) {
		for (Map.Entry<Pattern, Shape> entry : SELECTORS.entrySet()) {
			if (entry.getKey().matcher(line).find()) {
				this.selections.main(entry.getValue());
				return true;
			}
		}
		return false;
	}

	private void polygonPoint(Region region, Position position) {
		region.addPoint(new Position(position.x(), 0, position.z()));
		region.extendBounds((int) Math.floor(position.y()));
	}

	private Position position(Matcher m, int group) {
		return new Position(this.number(m, group), this.number(m, group + 1), this.number(m, group + 2));
	}

	private double number(Matcher m, int group) {
		return Double.parseDouble(m.group(group));
	}
}
