package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.Edit;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TimelineUtil {
	public static final String AIR = "minecraft:air";
	public static final Duration DESPAWN = Duration.ofMinutes(5);
	public static final double PICKUP_RANGE = 8;

	private TimelineUtil() {
	}

	public static boolean replayable(Edit edit, boolean items) {
		return edit.action().block() ? edit.block().resolved() : items && ground(edit);
	}

	public static boolean ground(Edit edit) {
		return edit.action() == Action.DROPPED || edit.action() == Action.PICKED_UP;
	}

	public static List<Edit> steps(Collection<Edit> edits, boolean items) {
		List<Edit> out = new ArrayList<>();
		for (Edit edit : edits) {
			if (replayable(edit, items)) {
				out.add(edit);
			}
		}
		out.sort(Comparator.comparing(Edit::time));
		return out;
	}

	public static List<Edit> onGround(List<Edit> steps, int applied) {
		List<Edit> lying = new ArrayList<>();
		for (int i = 0; i < applied && i < steps.size(); i++) {
			Edit edit = steps.get(i);
			if (edit.action() == Action.DROPPED) {
				lying.add(edit);
			} else if (edit.action() == Action.PICKED_UP) {
				lying.remove(source(lying, edit));
			}
		}
		if (applied > 0 && applied <= steps.size()) {
			Instant now = steps.get(applied - 1).time();
			lying.removeIf(edit -> Duration.between(edit.time(), now).compareTo(DESPAWN) > 0);
		}
		return lying;
	}

	public static Edit pickedFrom(List<Edit> steps, int index) {
		if (index < 0 || index >= steps.size() || steps.get(index).action() != Action.PICKED_UP) {
			return null;
		}
		return source(onGround(steps, index), steps.get(index));
	}

	private static Edit source(List<Edit> lying, Edit pickup) {
		for (int i = lying.size() - 1; i >= 0; i--) {
			Edit drop = lying.get(i);
			if (drop.block().equals(pickup.block()) && ItemUtil.same(drop.item(), pickup.item()) && near(drop, pickup)
					&& Duration.between(drop.time(), pickup.time()).compareTo(DESPAWN) <= 0) {
				return drop;
			}
		}
		return null;
	}

	private static boolean near(Edit a, Edit b) {
		double dx = a.pos().x() - b.pos().x();
		double dy = a.pos().y() - b.pos().y();
		double dz = a.pos().z() - b.pos().z();
		return dx * dx + dy * dy + dz * dz <= PICKUP_RANGE * PICKUP_RANGE;
	}

	public static String before(Edit edit) {
		if (!edit.action().block() || !edit.block().resolved()) {
			return null;
		}
		return edit.action() == Action.CREATED ? AIR : edit.block().id();
	}

	public static String after(Edit edit) {
		if (!edit.action().block() || !edit.block().resolved()) {
			return null;
		}
		return switch (edit.action()) {
			case CREATED -> edit.block().id();
			case REPLACED -> edit.replacedBy() != null && edit.replacedBy().resolved() ? edit.replacedBy().id() : null;
			default -> AIR;
		};
	}

	public static boolean placed(Edit edit) {
		return edit.action() != Action.DESTROYED;
	}

	public static int clamp(int index, int size) {
		return Math.max(0, Math.min(size, index));
	}

	public static String speedLabel(double speed) {
		return speed == Math.rint(speed) ? "×" + (long) speed : String.format(Locale.ROOT, "×%.1f", speed);
	}
}
