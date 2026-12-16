package com.nick22985.forensics.core;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.util.EditTextUtil;
import com.nick22985.forensics.api.util.ItemUtil;
import com.nick22985.lib.hook.ChatReceiveEvent;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.BlockPos;
import com.nick22985.lib.text.ClickAction;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.HoverEvent;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextColor;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ChatRewriter {
	private final ModuleContext ctx;
	private final ForensicsSettings settings;
	private BlockPos last;
	private int colour = -1;

	public ChatRewriter(ModuleContext ctx) {
		this.ctx = ctx;
		this.settings = ctx.services().get(ForensicsSettings.class);
	}

	public boolean active() {
		return this.settings.reformat();
	}

	public void rewrite(ChatReceiveEvent event, Edit edit, Text held) {
		if (!this.settings.reformat()) {
			return;
		}
		Text original = held == null ? event.original() : Text.join(List.of(held, Text.literal("\n"), event.original()));
		Text kind = this.ctx.tr("chat.kind", EditTextUtil.symbol(edit.action()), this.ctx.tr("legend." + edit.action().name().toLowerCase(Locale.ROOT)));
		Text hover = Text.join(List.of(original, Text.literal("\n"), kind.withStyle(Style.EMPTY.withColor(TextColor.rgb(EditTextUtil.colour(edit.action())))), Text.literal("\n"),
			this.ctx.tr("chat.select").withStyle(Style.EMPTY.withColor(Formatting.GRAY))));
		Style style = Style.EMPTY.withColor(this.colour(edit))
			.withClickEvent(new ClickEvent(ClickAction.RUN_COMMAND, EditTextUtil.pickCommand(edit)))
			.withHoverEvent(HoverEvent.showText(hover));
		Style teleport = Style.EMPTY.withColor(Formatting.DARK_AQUA)
			.withClickEvent(new ClickEvent(ClickAction.RUN_COMMAND, EditTextUtil.pickCommand(edit) + " tp"))
			.withHoverEvent(HoverEvent.showText(this.ctx.tr("chat.teleport")));
		List<Text> parts = new ArrayList<>();
		if (edit.item() == null) {
			parts.add(Text.literal(EditTextUtil.summary(edit, ZoneId.systemDefault(), Instant.now()), style));
		} else {
			parts.add(Text.literal(EditTextUtil.lead(edit, ZoneId.systemDefault(), Instant.now()), style));
			parts.add(Text.literal(EditTextUtil.block(edit), style.withHoverEvent(HoverEvent.showText(ItemUtil.tooltip(edit.item())))));
			parts.add(Text.literal(EditTextUtil.tail(edit), style));
		}
		parts.add(Text.literal(" "));
		parts.add(Text.literal("[tp]", teleport));
		event.replace(Text.join(parts));
	}

	private TextColor colour(Edit edit) {
		TextColor fallback = TextColor.rgb(EditTextUtil.colour(edit.action()));
		List<String> colours = this.settings.recolours();
		if (!this.settings.recolour() || colours.isEmpty()) {
			return fallback;
		}
		BlockPos pos = edit.pos();
		int distance = this.settings.recolourDistance();
		if (this.last == null || this.distanceSquared(this.last, pos) > distance * distance) {
			this.colour = (this.colour + 1) % colours.size();
		}
		this.last = pos;
		TextColor parsed = TextColor.parse(colours.get(Math.max(0, this.colour) % colours.size()));
		return parsed == null ? fallback : parsed;
	}

	private long distanceSquared(BlockPos a, BlockPos b) {
		long dx = a.x() - b.x();
		long dy = a.y() - b.y();
		long dz = a.z() - b.z();
		return dx * dx + dy * dy + dz * dz;
	}
}
