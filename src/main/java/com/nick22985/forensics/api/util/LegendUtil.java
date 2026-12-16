package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.Action;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextColor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/13/26 for NBT-Editor
 */
public final class LegendUtil {
	private static final String[] NOTES = {"legend.line", "legend.time", "legend.links", "legend.items"};

	private LegendUtil() {
	}

	public static Text title() {
		return ForensicsCommandUtil.message("legend.title");
	}

	public static List<Text> lines(boolean recolour) {
		List<Text> lines = new ArrayList<>();
		for (Action action : Action.values()) {
			Style colour = Style.EMPTY.withColor(TextColor.rgb(EditTextUtil.colour(action)));
			lines.add(Text.join(List.of(
				Text.literal(" " + EditTextUtil.symbol(action) + " ", colour.withBold(true)),
				ForensicsCommandUtil.message("legend." + action.name().toLowerCase(Locale.ROOT)).withStyle(colour))));
		}
		for (String note : NOTES) {
			lines.add(ForensicsCommandUtil.info(ForensicsCommandUtil.message(note)));
		}
		if (recolour) {
			lines.add(ForensicsCommandUtil.message("legend.recolour").withStyle(Style.EMPTY.withColor(Formatting.GOLD)));
		}
		return lines;
	}
}
