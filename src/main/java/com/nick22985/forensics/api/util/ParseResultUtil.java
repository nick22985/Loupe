package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.source.ContextCoords;
import com.nick22985.forensics.api.source.EditFound;
import com.nick22985.forensics.api.source.PageInfo;
import com.nick22985.forensics.api.source.ParseResult;
import com.nick22985.forensics.api.source.QueryEnd;
import com.nick22985.forensics.api.source.SumRow;
import com.nick22985.forensics.api.source.TeleportEcho;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ParseResultUtil {
	private ParseResultUtil() {
	}

	public static String describe(ParseResult result) {
		if (result instanceof EditFound found) {
			Edit edit = found.edit();
			String line = String.join(" ", "edit", found.rule(), edit.time().toString(), edit.precision().serializedName(), edit.player(), edit.action().name(), edit.block().id(),
				edit.replacedBy() == null ? "-" : edit.replacedBy().id(), Integer.toString(edit.pos().x()), Integer.toString(edit.pos().y()), Integer.toString(edit.pos().z()), edit.world());
			return edit.extra().isEmpty() ? line : line + " " + edit.extra();
		}
		if (result instanceof PageInfo page) {
			return "page " + page.rule() + " " + page.page() + "/" + page.pages();
		}
		if (result instanceof ContextCoords coords) {
			return "coords " + coords.rule() + " " + coords.pos().x() + " " + coords.pos().y() + " " + coords.pos().z() + (coords.world() == null ? "" : " " + coords.world());
		}
		if (result instanceof SumRow sum) {
			return "sum " + sum.rule() + " " + sum.block().id() + " " + sum.created() + " " + sum.destroyed();
		}
		if (result instanceof TeleportEcho echo) {
			return "teleport " + echo.rule() + " " + echo.pos().x() + " " + echo.pos().y() + " " + echo.pos().z();
		}
		return (result instanceof QueryEnd ? "end " : "header ") + result.rule();
	}
}
