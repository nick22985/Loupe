package com.nick22985.lib.update;

import com.nick22985.lib.config.Setting;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.module.ModuleInfo;
import com.nick22985.lib.platform.ModFile;
import com.nick22985.lib.platform.Scheduler;
import com.nick22985.lib.text.ClickAction;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.HoverEvent;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.util.ErrorUtil;
import com.nick22985.lib.util.ReleaseUtil;
import com.nick22985.lib.util.VersionUtil;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public final class UpdateChecker {
	public static final String COMMAND = "/loupe update";
	private static final String LIB = "nick22985lib";

	private final ModuleContext ctx;
	private final Setting<Boolean> enabled;
	private final Setting<Boolean> notify;
	private final Setting<Boolean> prereleases;
	private final Setting<String> skipped;
	private final ReleaseFeed feed;
	private final UpdateInstaller installer;
	private UpdateState state = UpdateState.IDLE;
	private UpdatePlan plan;
	private UpdatePlan waiting;
	private volatile CompletableFuture<UpdatePlan> request;
	private boolean checked;
	private String checkError;
	private String downloadError;
	private int progress;
	private int revision;

	public UpdateChecker(ModuleContext ctx, Setting<Boolean> enabled, Setting<Boolean> notify, Setting<Boolean> prereleases, Setting<String> skipped, ReleaseFeed feed, UpdateInstaller installer) {
		this.ctx = ctx;
		this.enabled = enabled;
		this.notify = notify;
		this.prereleases = prereleases;
		this.skipped = skipped;
		this.feed = feed;
		this.installer = installer;
	}

	public String current() {
		return VersionUtil.base(this.ctx.platform().game().modVersion());
	}

	public String gameVersion() {
		return this.ctx.platform().game().versionName();
	}

	public UpdateState state() {
		return this.state;
	}

	public UpdatePlan plan() {
		return this.plan;
	}

	public boolean checked() {
		return this.checked;
	}

	public String checkError() {
		return this.checkError;
	}

	public String downloadError() {
		return this.downloadError;
	}

	public int progress() {
		return this.progress;
	}

	public int revision() {
		return this.revision;
	}

	public List<Setting<Boolean>> options() {
		return List.of(this.enabled, this.notify, this.prereleases);
	}

	public boolean enabled() {
		return this.enabled.get();
	}

	public boolean skipped(UpdatePlan plan) {
		return plan.release().version().equals(this.skipped.get());
	}

	public void open() {
		this.ctx.client().screens().open(new UpdateScreen(this));
		if (this.enabled.get() && !this.checked) {
			this.check(false);
		}
	}

	public void checkNow() {
		this.ctx.client().screens().open(new UpdateScreen(this));
		this.check(false);
	}

	public void check(boolean automatic) {
		if (this.state != UpdateState.IDLE && this.state != UpdateState.FAILED) {
			return;
		}
		this.state = UpdateState.CHECKING;
		this.checkError = null;
		this.changed();
		List<ModFile> installed = this.installed();
		this.request = this.ctx.platform().scheduler().async(() -> this.fetch(installed));
		this.request.whenComplete((plan, error) -> this.ctx.platform().scheduler().client(() -> this.checked(plan, error, automatic)));
	}

	public UpdatePlan await() {
		CompletableFuture<UpdatePlan> request = this.request;
		if (request == null) {
			return null;
		}
		try {
			return request.join();
		} catch (CompletionException e) {
			return null;
		}
	}

	private UpdatePlan fetch(List<ModFile> installed) {
		try {
			String oldest = this.current();
			for (ModFile file : installed) {
				if (VersionUtil.newer(oldest, file.version())) {
					oldest = VersionUtil.base(file.version());
				}
			}
			Release latest = ReleaseUtil.latest(this.feed.releases(), oldest, this.prereleases.get());
			return latest == null ? null : ReleaseUtil.plan(latest, installed);
		} catch (IOException e) {
			throw new CompletionException(e);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new CompletionException(e);
		}
	}

	private List<ModFile> installed() {
		Set<String> ids = new LinkedHashSet<>();
		ids.add(ReleaseUtil.BUNDLE);
		ids.add(LIB);
		for (ModuleInfo info : this.ctx.kernel().modules()) {
			ids.add(this.ctx.kernel().namespace(info.id()));
		}
		List<ModFile> files = new ArrayList<>();
		for (String id : ids) {
			ModFile file = this.ctx.platform().game().modFile(id);
			if (file != null) {
				files.add(file);
			}
		}
		return files;
	}

	private void checked(UpdatePlan plan, Throwable error, boolean automatic) {
		this.checked = true;
		if (error != null) {
			Throwable cause = ErrorUtil.unwrap(error);
			this.ctx.log().warn("Update check failed", cause);
			this.checkError = ErrorUtil.describe(cause);
			this.state = UpdateState.IDLE;
			this.changed();
			return;
		}
		this.plan = plan;
		boolean pending = plan != null && plan.release().version().equals(this.installer.pendingVersion());
		this.state = pending ? UpdateState.READY : UpdateState.IDLE;
		this.changed();
		if (automatic && plan != null && !pending && !this.skipped(plan) && this.notify.get()) {
			this.waiting = plan;
		}
	}

	public void tick(boolean inWorld) {
		UpdatePlan plan = this.waiting;
		if (plan == null) {
			return;
		}
		if (this.ctx.client().screens().atTitle()) {
			this.waiting = null;
			this.ctx.client().screens().open(new UpdateScreen(this));
		} else if (inWorld) {
			this.waiting = null;
			Text available = this.ctx.tr("chat.available", plan.release().version());
			this.ctx.client().screens().toast(this.ctx.tr("title"), available);
			Style link = Style.EMPTY.withColor(Formatting.YELLOW).withClickEvent(new ClickEvent(ClickAction.RUN_COMMAND, COMMAND)).withHoverEvent(HoverEvent.showText(this.ctx.tr("chat.show.hover")));
			this.ctx.client().chat().message(available.withStyle(Style.EMPTY.withColor(Formatting.GOLD)).append(Text.literal(" ")).append(this.ctx.tr("chat.show").withStyle(link)));
		}
	}

	public void install() {
		UpdatePlan plan = this.plan;
		if (plan == null || !plan.installable() || this.state == UpdateState.CHECKING || this.state == UpdateState.DOWNLOADING) {
			return;
		}
		this.state = UpdateState.DOWNLOADING;
		this.progress = 0;
		this.downloadError = null;
		this.changed();
		Scheduler scheduler = this.ctx.platform().scheduler();
		scheduler.async(() -> {
			try {
				this.installer.download(plan, count -> scheduler.client(() -> this.progress = count));
				return plan;
			} catch (IOException e) {
				throw new CompletionException(e);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				throw new CompletionException(e);
			}
		}).whenComplete((result, error) -> scheduler.client(() -> {
			Throwable cause = ErrorUtil.unwrap(error);
			if (cause != null) {
				this.ctx.log().warn("Update download failed", cause);
				this.downloadError = ErrorUtil.describe(cause);
			}
			this.state = cause == null ? UpdateState.READY : UpdateState.FAILED;
			this.changed();
		}));
	}

	private void changed() {
		this.revision++;
	}

	public void skip(UpdatePlan plan) {
		this.skipped.set(plan.release().version());
		this.ctx.kernel().config().saveIfDirty();
		this.changed();
	}

	public void save() {
		this.ctx.kernel().config().saveIfDirty();
	}

	public void openPage(UpdatePlan plan) {
		this.ctx.client().system().openUrl(plan.release().page());
	}

	public void quit() {
		this.ctx.client().system().quit();
	}

	public void apply() {
		this.installer.apply();
	}

	public Text tr(String suffix, Object... args) {
		return this.ctx.tr(suffix, args);
	}
}
