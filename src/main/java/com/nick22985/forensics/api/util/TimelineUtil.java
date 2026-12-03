package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.Edit;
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

	private TimelineUtil() {
	}

	public static boolean replayable(Edit edit) {
		return edit.action() == Action.CREATED || edit.action() == Action.DESTROYED || edit.action() == Action.REPLACED;
	}

	public static List<Edit> steps(Collection<Edit> edits) {
		List<Edit> out = new ArrayList<>();
		for (Edit edit : edits) {
			if (replayable(edit) && edit.block().resolved()) {
				out.add(edit);
			}
		}
		out.sort(Comparator.comparing(Edit::time));
		return out;
	}

	public static String before(Edit edit) {
		if (!edit.block().resolved()) {
			return null;
		}
		return edit.action() == Action.CREATED ? AIR : edit.block().id();
	}

	public static String after(Edit edit) {
		if (!edit.block().resolved()) {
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
