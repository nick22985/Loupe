package com.nick22985.nbteditor.tabs.display;

import com.nick22985.lib.data.AnimationFrame;
import com.nick22985.lib.data.TextureAnimation;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.Key;
import com.nick22985.lib.ui.KeyInput;
import com.nick22985.lib.ui.MouseInput;
import com.nick22985.lib.ui.PixelImage;
import com.nick22985.lib.ui.PixelSprites;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.WidgetGroup;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.Dropdown;
import com.nick22985.lib.util.DrawUtil;
import java.util.List;
import java.util.Locale;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class FrameViewer extends WidgetGroup {
	private static final int THUMB = 18;
	private static final int THUMB_GAP = 2;
	private static final int CONTROL = 22;
	private static final int CONTROL_GAP = 2;
	private static final int GAP = 4;
	private static final int CHECKER = 4;
	private static final long TICK_NANOS = 50_000_000L;

	private final ModuleContext ctx;
	private final Dropdown<TextureFrames> picker;
	private final Button first;
	private final Button previous;
	private final Button play;
	private final Button next;
	private final Button last;
	private TextureFrames texture;
	private int position;
	private boolean playing;
	private long clock;
	private long lastNanos;

	public FrameViewer(ModuleContext ctx, List<TextureFrames> textures) {
		this.ctx = ctx;
		this.texture = textures.get(0);
		this.picker = this.add(new Dropdown<>(textures, this.texture, frames -> Text.literal(frames.label()), this::show));
		this.picker.visible(textures.size() > 1);
		this.first = this.control(PixelSprites.FIRST, "models.frames.first", () -> this.go(0));
		this.previous = this.control(PixelSprites.LEFT, "models.frames.previous", () -> this.go(this.position - 1));
		this.play = this.control(PixelSprites.PLAY, "models.frames.play", this::toggle);
		this.next = this.control(PixelSprites.RIGHT, "models.frames.next", () -> this.go(this.position + 1));
		this.last = this.control(PixelSprites.LAST, "models.frames.last", () -> this.go(this.count() - 1));
		this.show(this.texture);
	}

	private Button control(String[] icon, String tip, Runnable action) {
		Button button = this.add(new Button(Text.EMPTY, action));
		button.icon(icon, Theme.TEXT);
		button.tooltip(this.ctx.tr(tip));
		return button;
	}

	public TextureFrames texture() {
		return this.texture;
	}

	public int position() {
		return this.position;
	}

	public boolean playing() {
		return this.playing;
	}

	private void show(TextureFrames frames) {
		this.texture = frames;
		this.position = 0;
		this.playing = frames.animation().animated();
		this.clock = 0;
		this.lastNanos = System.nanoTime();
		this.refresh();
	}

	private int count() {
		return this.texture.animation().frames().size();
	}

	public void go(int position) {
		this.playing = false;
		this.position = Math.floorMod(position, this.count());
		this.refresh();
	}

	public void toggle() {
		this.playing = !this.playing && this.texture.animation().animated();
		this.clock = 0;
		this.lastNanos = System.nanoTime();
		this.refresh();
	}

	private void refresh() {
		boolean animated = this.texture.animation().animated();
		for (Button button : List.of(this.first, this.previous, this.play, this.next, this.last)) {
			button.enabled(animated);
		}
		this.play.icon(this.playing ? PixelSprites.PAUSE : PixelSprites.PLAY, Theme.TEXT);
		this.play.tooltip(this.ctx.tr(this.playing ? "models.frames.pause" : "models.frames.play"));
	}

	@Override
	protected void onLayout() {
		this.picker.bounds(this.x, this.y, this.width, Theme.BUTTON_HEIGHT);
		int controlsY = this.bottom() - Theme.BUTTON_HEIGHT;
		int controlX = this.x;
		for (Button button : List.of(this.first, this.previous, this.play, this.next, this.last)) {
			button.bounds(controlX, controlsY, CONTROL, Theme.BUTTON_HEIGHT);
			controlX += CONTROL + CONTROL_GAP;
		}
	}

	private int viewTop() {
		return this.picker.visible() ? this.y + Theme.BUTTON_HEIGHT + GAP : this.y;
	}

	private int stripY() {
		return this.bottom() - Theme.BUTTON_HEIGHT - GAP - THUMB;
	}

	private int infoY() {
		return this.stripY() - GAP - Theme.LINE * 2;
	}

	private int viewBottom() {
		return this.infoY() - GAP;
	}

	private int visibleThumbs() {
		return Math.max(1, (this.width + THUMB_GAP) / (THUMB + THUMB_GAP));
	}

	private int firstThumb() {
		int visible = this.visibleThumbs();
		return Math.max(0, Math.min(this.position - visible / 2, this.count() - visible));
	}

	private void advance() {
		long now = System.nanoTime();
		long elapsed = now - this.lastNanos;
		this.lastNanos = now;
		if (!this.playing) {
			return;
		}
		this.clock += Math.min(elapsed, TICK_NANOS * 20);
		long due = this.texture.step(this.position).time() * TICK_NANOS;
		while (this.clock >= due) {
			this.clock -= due;
			this.position = (this.position + 1) % this.count();
			due = this.texture.step(this.position).time() * TICK_NANOS;
		}
	}

	@Override
	protected void renderBackground(Canvas canvas, int mouseX, int mouseY, float delta) {
		this.advance();
		TextureAnimation animation = this.texture.animation();
		int top = this.viewTop();
		int areaHeight = this.viewBottom() - top;
		DrawUtil.well(canvas, this.x, top, this.width, areaHeight);
		double fit = Math.min((this.width - 4) / (double) animation.frameWidth(), (areaHeight - 4) / (double) animation.frameHeight());
		double scale = fit >= 1 ? Math.floor(fit) : fit;
		int drawWidth = Math.max(1, (int) (animation.frameWidth() * scale));
		int drawHeight = Math.max(1, (int) (animation.frameHeight() * scale));
		int drawX = this.x + (this.width - drawWidth) / 2;
		int drawY = top + (areaHeight - drawHeight) / 2;
		DrawUtil.checkerboard(canvas, drawX, drawY, drawWidth, drawHeight, Math.max(CHECKER, (int) scale));
		canvas.image(this.texture.frame(this.position), drawX, drawY, drawX + drawWidth, drawY + drawHeight);
		this.info(canvas, animation);
		this.strip(canvas, mouseX, mouseY);
		Text counter = Text.literal((this.position + 1) + " / " + this.count());
		DrawUtil.textRight(canvas, counter, this.right(), this.bottom() - Theme.BUTTON_HEIGHT + 4, Theme.LABEL);
	}

	private void info(Canvas canvas, TextureAnimation animation) {
		int infoY = this.infoY();
		if (!animation.animated()) {
			DrawUtil.textClipped(canvas, this.ctx.tr("models.frames.still", this.texture.sheetWidth(), this.texture.sheetHeight()), this.x, infoY, this.width, Theme.LABEL);
			return;
		}
		AnimationFrame step = this.texture.step(this.position);
		Text at = this.ctx.tr("models.frames.at", this.position + 1, this.count(), step.index(), step.time(), this.seconds(step.time()));
		DrawUtil.textClipped(canvas, at, this.x, infoY, this.width, Theme.TEXT);
		String key = animation.interpolate() ? "models.frames.sheet.blended" : "models.frames.sheet";
		Text sheet = this.ctx.tr(key, animation.frameWidth(), animation.frameHeight(), animation.sheetFrames(), this.seconds(animation.totalTicks()));
		DrawUtil.textClipped(canvas, sheet, this.x, infoY + Theme.LINE, this.width, Theme.FAINT);
	}

	private String seconds(int ticks) {
		return String.format(Locale.ROOT, "%.2f", ticks / 20.0);
	}

	private void strip(Canvas canvas, int mouseX, int mouseY) {
		int stripY = this.stripY();
		int start = this.firstThumb();
		int end = Math.min(this.count(), start + this.visibleThumbs());
		TextureAnimation animation = this.texture.animation();
		for (int i = start; i < end; i++) {
			int thumbX = this.x + (i - start) * (THUMB + THUMB_GAP);
			boolean hovered = DrawUtil.inside(mouseX, mouseY, thumbX, stripY, THUMB, THUMB);
			DrawUtil.rect(canvas, thumbX, stripY, THUMB, THUMB, hovered ? Theme.ROW_HOVER : Theme.ROW_SELECTED);
			double fit = Math.min((THUMB - 2) / (double) animation.frameWidth(), (THUMB - 2) / (double) animation.frameHeight());
			int thumbWidth = Math.max(1, (int) (animation.frameWidth() * fit));
			int thumbHeight = Math.max(1, (int) (animation.frameHeight() * fit));
			PixelImage image = this.texture.frame(i);
			int imageX = thumbX + (THUMB - thumbWidth) / 2;
			int imageY = stripY + (THUMB - thumbHeight) / 2;
			canvas.image(image, imageX, imageY, imageX + thumbWidth, imageY + thumbHeight);
			if (i == this.position) {
				DrawUtil.outline(canvas, thumbX, stripY, THUMB, THUMB, Theme.YELLOW);
			}
		}
	}

	@Override
	public boolean mouseClicked(MouseInput input) {
		if (!input.left()) {
			return false;
		}
		int stripY = this.stripY();
		if (input.y() >= stripY && input.y() < stripY + THUMB && input.x() >= this.x) {
			int column = (int) ((input.x() - this.x) / (THUMB + THUMB_GAP));
			int index = this.firstThumb() + column;
			if (column < this.visibleThumbs() && index < this.count()) {
				this.go(index);
				this.playClick();
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
		if (deltaY == 0 || !this.texture.animation().animated() || mouseY < this.viewTop() || mouseY >= this.stripY() + THUMB) {
			return false;
		}
		this.go(this.position + (deltaY > 0 ? -1 : 1));
		return true;
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		if (!this.texture.animation().animated()) {
			return false;
		}
		if (input.is(Key.LEFT) || input.is(Key.RIGHT)) {
			this.go(this.position + (input.is(Key.LEFT) ? -1 : 1));
			return true;
		}
		if (input.is(Key.HOME) || input.is(Key.END)) {
			this.go(input.is(Key.HOME) ? 0 : this.count() - 1);
			return true;
		}
		if (input.is(Key.SPACE)) {
			this.toggle();
			return true;
		}
		return false;
	}

	@Override
	public boolean focusable() {
		return true;
	}
}
