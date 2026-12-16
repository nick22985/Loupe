package com.nick22985.lib.update;

import com.nick22985.lib.config.ConfigSection;
import com.nick22985.lib.config.Setting;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.module.Module;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.ui.settings.SettingsAction;
import com.nick22985.lib.ui.tool.ToolTab;
import com.nick22985.lib.util.VersionUtil;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public final class UpdateModule implements Module {
	private static final String API = "https://api.github.com/repos/nick22985/Loupe/releases?per_page=20";
	private static final String API_PROPERTY = "nick22985lib.updates.api";
	private static final int TOOL_ORDER = 1100;

	private UpdateChecker checker;

	@Override
	public String id() {
		return "updates";
	}

	@Override
	public boolean clientOnly() {
		return true;
	}

	@Override
	public void init(ModuleContext ctx) {
		ConfigSection config = ctx.config();
		String version = ctx.platform().game().modVersion();
		Setting<Boolean> enabled = config.bool("check", true);
		Setting<Boolean> notify = config.bool("notify", true);
		Setting<Boolean> prereleases = config.bool("prereleases", VersionUtil.prerelease(version));
		Setting<String> skipped = config.string("skipped", "").hidden();
		ReleaseFeed feed = new ReleaseFeed(() -> System.getProperty(API_PROPERTY, API), "Loupe/" + VersionUtil.base(version));
		UpdateInstaller installer = new UpdateInstaller(ctx.dataDir().resolve("updates"), feed::download, ctx.log());
		installer.load();
		this.checker = ctx.services().provide(UpdateChecker.class, new UpdateChecker(ctx, enabled, notify, prereleases, skipped, feed, installer));
		ctx.register(ToolTab.REGISTRY, "updates", ToolTab.of(ctx.tr("tool"), UpdateScreen.class, this.checker::open), TOOL_ORDER);
		ctx.register(SettingsAction.REGISTRY, "check", new SettingsAction(this.id(), ctx.tr("check_now"), this.checker::checkNow));
		ctx.hooks().on(CoreHooks.CLIENT_TICK, event -> this.checker.tick(event.inWorld()));
	}

	@Override
	public void ready(ModuleContext ctx) {
		boolean auto = !ctx.platform().game().isDevelopment() || System.getProperty(API_PROPERTY) != null;
		if (this.checker.enabled() && auto) {
			this.checker.check(true);
		}
	}

	@Override
	public void shutdown(ModuleContext ctx) {
		this.checker.apply();
	}
}
