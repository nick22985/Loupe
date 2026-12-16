package com.nick22985.forensics.timeline;

import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.forensics.api.Timeline;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.render.WorldLayer;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TimelineModule implements Module {
	@Override
	public String id() {
		return "forensics-timeline";
	}

	@Override
	public List<String> dependencies() {
		return List.of("forensics");
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		TimelinePlayer player = new TimelinePlayer(ctx, new TimelineSettings(ctx.config()));
		ctx.services().provide(Timeline.class, player);
		ctx.register(WorldLayer.REGISTRY, "forensics_timeline", new TimelineLayer(player));
		ctx.register(ForensicsTab.REGISTRY, "timeline", new TimelineTab(ctx, player), 150);
		ctx.hooks().on(CoreHooks.WORLD_LEAVE, event -> player.discard());
		ctx.services().get(ForensicsSettings.class).enabled().onChange(on -> {
			if (!on) {
				player.stop();
			}
		});
		player.settings().blocks().onChange(on -> {
			if (on) {
				player.reapply();
			} else {
				player.restore();
			}
		});
		new TimelineHud(ctx, player).register();
		new TimelineCommands(ctx, player).register();
		new TimelineKeys(ctx, player).register();
	}
}
