package com.nick22985.forensics.highlights;

import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.highlights.util.HighlightUtil;
import com.nick22985.lib.hook.ChatReceiveEvent;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class HighlightChat {
	public static final int PRIORITY = 1000;
	private final ModuleContext ctx;
	private final HighlightSettings settings;

	public HighlightChat(ModuleContext ctx, HighlightSettings settings) {
		this.ctx = ctx;
		this.settings = settings;
	}

	public void register() {
		this.ctx.hooks().on(CoreHooks.CHAT_RECEIVE, PRIORITY, this::receive);
	}

	private void receive(ChatReceiveEvent event) {
		if (!this.ctx.services().get(ForensicsSettings.class).on() || !this.settings.enabled().get() || event.overlay() || !this.settings.scope().get().accepts(event.kind())) {
			return;
		}
		List<HighlightRule> rules = this.settings.rules();
		if (rules.isEmpty()) {
			return;
		}
		Text resolved = this.ctx.client().chat().resolve(event.message());
		Text highlighted = HighlightUtil.apply(resolved, rules);
		if (highlighted != resolved) {
			event.replace(highlighted);
		}
	}
}
