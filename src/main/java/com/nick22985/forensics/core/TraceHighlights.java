package com.nick22985.forensics.core;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.util.ItemUtil;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.hook.TooltipEvent;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.GameItem;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.container.SlotHighlight;
import java.util.List;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 12/13/26 for NBT-Editor
 */
public final class TraceHighlights {
	private final ModuleContext ctx;

	public TraceHighlights(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public void register() {
		this.ctx.register(SlotHighlight.REGISTRY, "traced", new SlotHighlight(item -> this.traced(item, () -> item.tooltip(false)) == null ? 0 : Theme.GOLD));
		this.ctx.hooks().on(CoreHooks.ITEM_TOOLTIP, this::tooltip);
	}

	private void tooltip(TooltipEvent event) {
		List<Text> lines = List.copyOf(event.lines());
		Edit target = this.traced(event.item(), () -> lines);
		if (target != null) {
			event.lines().add(this.ctx.tr("trace.slot").withStyle(Style.EMPTY.withColor(Formatting.GOLD)));
		}
	}

	private Edit traced(GameItem item, Supplier<List<Text>> tooltip) {
		if (!this.ctx.services().get(ForensicsSettings.class).on()) {
			return null;
		}
		Session session = this.ctx.services().get(Sessions.class).active();
		if (session == null || session.filter().list().isEmpty()) {
			return null;
		}
		return ItemUtil.traced(session.filter().list(), item.id(), tooltip);
	}
}
