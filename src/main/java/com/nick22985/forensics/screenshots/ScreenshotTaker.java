package com.nick22985.forensics.screenshots;

import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.screenshots.util.ScreenshotUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.ScreenshotResult;
import com.nick22985.lib.platform.ScreenshotService;
import com.nick22985.lib.text.ClickAction;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.HoverEvent;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ScreenshotTaker {
	private final ModuleContext ctx;
	private final ScreenshotSettings settings;
	private Path last;

	public ScreenshotTaker(ModuleContext ctx, ScreenshotSettings settings) {
		this.ctx = ctx;
		this.settings = settings;
	}

	public Path last() {
		return this.last;
	}

	public String player() {
		Edit edit = this.ctx.services().find(Selection.class).map(Selection::edit).orElse(null);
		return edit == null ? null : edit.player();
	}

	public void take(String player) {
		ScreenshotService screenshots = this.ctx.client().screenshots();
		Path directory = screenshots.directory();
		String name = ScreenshotUtil.unique(ScreenshotUtil.name(LocalDateTime.now(), player == null ? this.player() : player,
			this.settings.playerFolder(), this.settings.playerSuffix(), this.settings.dateFolder()), candidate -> Files.exists(directory.resolve(candidate)));
		if (name == null) {
			this.ctx.client().chat().message(this.ctx.tr("screenshot.no_name").withStyle(Style.EMPTY.withColor(Formatting.RED)));
			return;
		}
		screenshots.capture(name, this::finished);
	}

	private void finished(ScreenshotResult result) {
		if (!result.ok()) {
			this.ctx.client().chat().message(this.ctx.tr("screenshot.failed", result.error()).withStyle(Style.EMPTY.withColor(Formatting.RED)));
			return;
		}
		this.last = result.path();
		Path directory = this.ctx.client().screenshots().directory();
		Style link = Style.EMPTY.withColor(Formatting.AQUA).withUnderlined(true)
			.withClickEvent(new ClickEvent(ClickAction.OPEN_FILE, result.path().toString()))
			.withHoverEvent(HoverEvent.showText(this.ctx.tr("screenshot.open")));
		Text name = Text.literal(directory.relativize(result.path()).toString().replace('\\', '/'), link);
		this.ctx.client().chat().message(this.ctx.tr("screenshot.saved", name).withStyle(Style.EMPTY.withColor(Formatting.GRAY)));
	}
}
