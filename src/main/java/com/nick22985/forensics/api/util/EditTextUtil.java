package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.Action;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.TimePrecision;
import com.nick22985.lib.platform.BlockPos;
import java.time.Instant;
import java.time.ZoneId;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class EditTextUtil {
	private EditTextUtil() {
	}

	public static String symbol(Action action) {
		return switch (action) {
			case CREATED -> "+";
			case DESTROYED -> "-";
			case REPLACED -> "~";
			case KILLED -> "x";
			case INTERACTED -> "*";
			case ADDED -> ">";
			case REMOVED -> "<";
			case DROPPED -> "v";
			case PICKED_UP -> "^";
		};
	}

	public static int colour(Action action) {
		return switch (action) {
			case CREATED -> 0x55FF55;
			case DESTROYED -> 0xFF5555;
			case REPLACED -> 0xFFAA00;
			case KILLED -> 0xAA0000;
			case INTERACTED -> 0x55FFFF;
			case ADDED -> 0x5599FF;
			case REMOVED -> 0xFF55FF;
			case DROPPED -> 0xFFFF55;
			case PICKED_UP -> 0xDDAA77;
		};
	}

	public static String coords(BlockPos pos) {
		return pos.x() + " " + pos.y() + " " + pos.z();
	}

	public static String when(Edit edit, ZoneId zone, Instant now) {
		if (edit.precision() == TimePrecision.RELATIVE) {
			return "~" + TimeUtil.ago(edit.time(), now);
		}
		return TimeUtil.clock(edit.time(), zone);
	}

	public static String block(Edit edit) {
		String block = edit.itemName() == null ? edit.block().path() : edit.itemName();
		if (edit.action() == Action.REPLACED && edit.replacedBy() != null) {
			return block + ">" + edit.replacedBy().path();
		}
		if (edit.action().item() && !edit.extra().isEmpty()) {
			return block + " " + edit.extra();
		}
		return block;
	}

	public static String summary(Edit edit, ZoneId zone, Instant now) {
		return lead(edit, zone, now) + block(edit) + tail(edit);
	}

	public static String lead(Edit edit, ZoneId zone, Instant now) {
		return when(edit, zone, now) + " " + edit.player() + " " + symbol(edit.action()) + (edit.action().item() ? " " : "");
	}

	public static String tail(Edit edit) {
		return " (" + coords(edit.pos()) + ")";
	}

	public static String pickCommand(Edit edit) {
		return "/forensics pick " + coords(edit.pos()) + " " + edit.time().toEpochMilli() + " " + edit.player();
	}
}
