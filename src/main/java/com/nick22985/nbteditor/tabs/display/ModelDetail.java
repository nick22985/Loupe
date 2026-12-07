package com.nick22985.nbteditor.tabs.display;

import com.nick22985.lib.data.ModelEntry;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.GameItem;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.PixelSprites;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.WidgetGroup;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.ItemModelUtil;
import com.nick22985.lib.util.TextWrapUtil;
import com.nick22985.lib.util.WidgetSizeUtil;
import com.nick22985.nbteditor.api.util.NbtFileUtil;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class ModelDetail extends WidgetGroup {
	private static final int LINE = 9;
	private static final int HINT_LINES = 2;
	private static final int FRAMES_WIDTH = 56;
	private static final int COMMAND_ROOM = LINE * 2 + 8;

	private final PackModelsScreen screen;
	private final ModuleContext ctx;
	private final Button give;
	private final Button apply;
	private final Button copyId;
	private final Button copyGive;
	private final Button frames;
	private final Button compare;

	public ModelDetail(PackModelsScreen screen, ModuleContext ctx) {
		this.screen = screen;
		this.ctx = ctx;
		this.give = this.add(new Button(ctx.tr("models.give"), () -> this.act(screen::give)));
		this.apply = this.add(new Button(ctx.tr("models.apply"), () -> this.act(screen::apply)));
		this.copyId = this.add(new Button(ctx.tr("models.copy_id"), () -> this.act(screen::copyId)));
		this.copyGive = this.add(new Button(ctx.tr("models.copy_give"), () -> this.act(screen::copyGive)));
		this.frames = this.add(new Button(ctx.tr("models.frames"), () -> this.act(screen::frames)));
		this.frames.icon(PixelSprites.PLAY, Theme.TEXT);
		this.frames.tooltip(ctx.tr("models.frames.tip"));
		this.compare = this.add(new Button(ctx.tr("models.compare"), () -> this.act(screen::compare)));
		this.compare.icon(PixelSprites.GRID, ModelFlag.DUPLICATE.color());
		this.compare.tooltip(ctx.tr("models.compare.tip"));
	}

	private void act(Consumer<ModelEntry> action) {
		ModelEntry entry = this.screen.selected();
		if (entry != null) {
			action.accept(entry);
		}
	}

	@Override
	protected void onLayout() {
		int half = (this.width - 3) / 2;
		int second = this.buttonsTop() + Theme.BUTTON_HEIGHT + 3;
		this.give.bounds(this.x, this.buttonsTop(), half, Theme.BUTTON_HEIGHT);
		this.apply.bounds(this.x + half + 3, this.buttonsTop(), this.width - half - 3, Theme.BUTTON_HEIGHT);
		this.copyId.bounds(this.x, second, half, Theme.BUTTON_HEIGHT);
		this.copyGive.bounds(this.x + half + 3, second, this.width - half - 3, Theme.BUTTON_HEIGHT);
		int box = this.preview() * 16 + 8;
		int buttonY = this.compact() ? this.y + box + 6 : this.y + box - Theme.BUTTON_HEIGHT;
		int right = this.right();
		for (Button button : List.of(this.frames, this.compare)) {
			if (!button.visible()) {
				continue;
			}
			int width = this.host() == null ? FRAMES_WIDTH : WidgetSizeUtil.buttonWidth(this.host(), button.label()) + DrawUtil.spriteWidth(PixelSprites.PLAY) + 3;
			button.bounds(right - width, buttonY, width, Theme.BUTTON_HEIGHT);
			right -= width + 3;
		}
	}

	private int buttonsTop() {
		return this.y + this.height - HINT_LINES * LINE - 2 - Theme.BUTTON_HEIGHT * 2 - 3;
	}

	public void refresh() {
		ModelEntry entry = this.screen.selected();
		boolean shown = entry != null;
		this.give.visible(shown);
		this.apply.visible(shown);
		this.copyId.visible(shown);
		this.copyGive.visible(shown);
		boolean animated = shown && !this.screen.animatedTextures(entry).isEmpty();
		ModelTextures textures = this.screen.textures();
		boolean duplicated = shown && textures != null && !textures.duplicates(entry.model()).isEmpty();
		if (animated != this.frames.visible() || duplicated != this.compare.visible()) {
			this.frames.visible(animated);
			this.compare.visible(duplicated);
			this.onLayout();
		}
		if (shown) {
			this.give.enabled(this.screen.creative());
			this.apply.enabled(this.screen.applyBlock(entry) == null);
		}
	}

	private boolean compact() {
		return this.buttonsTop() - this.y < 3 * 16 + 8 + 6 + 4 * (LINE + 1) + 3 + LINE + 5 + 3;
	}

	private int preview() {
		if (this.compact()) {
			return 2;
		}
		return this.width >= 170 ? 4 : 3;
	}

	@Override
	protected void renderBackground(Canvas canvas, int mouseX, int mouseY, float delta) {
		ModelEntry entry = this.screen.selected();
		if (entry == null) {
			int top = this.y + 2;
			for (Text line : canvas.wrap(this.ctx.tr("models.select"), this.width)) {
				DrawUtil.text(canvas, line, this.x, top, Theme.FAINT);
				top += LINE + 1;
			}
			return;
		}
		int limit = this.buttonsTop() - 3;
		canvas.pushClip(this.x, this.y, this.width, limit - this.y);
		GameItem item = this.screen.item(entry);
		int scale = this.preview();
		int box = scale * 16 + 8;
		DrawUtil.well(canvas, this.x, this.y, box, box);
		canvas.pushClip(this.x + 1, this.y + 1, box - 2, box - 2);
		canvas.item(item, this.x + 4, this.y + 4, scale, false);
		canvas.popClip();
		int infoX = this.x + box + 6;
		int infoWidth = this.right() - infoX;
		int top = this.y + 1;
		List<Text> title = TextWrapUtil.wrap(canvas, Text.literal(entry.model().label()), infoWidth);
		for (int i = 0; i < Math.min(2, title.size()); i++) {
			DrawUtil.textClipped(canvas, title.get(i), infoX, top, infoWidth, Theme.TEXT);
			top += LINE + 1;
		}
		Text pack = entry.pack().isEmpty() ? this.ctx.tr("models.pack.unknown") : Text.literal(entry.pack());
		DrawUtil.textClipped(canvas, pack, infoX, top, infoWidth, Theme.FAINT);
		top += LINE + 1;
		String folder = this.screen.realFolder(entry);
		if (!folder.isEmpty()) {
			DrawUtil.textClipped(canvas, folder + "/", infoX, top, infoWidth, Theme.FAINT);
		}
		if (!this.compact()) {
			int slotY = this.y + box - Theme.SLOT;
			canvas.slot(infoX, slotY);
			canvas.pushClip(infoX + 1, slotY + 1, 16, 16);
			canvas.item(item, infoX + 1, slotY + 1, 1.0F, false);
			canvas.popClip();
			int slotText = (this.frames.visible() ? this.frames.x() - 4 : this.right()) - infoX - Theme.SLOT - 4;
			DrawUtil.textClipped(canvas, this.ctx.tr("models.in_slot"), infoX + Theme.SLOT + 4, slotY + 5, slotText, Theme.FAINT);
		}
		top = this.y + box + 6;
		if (this.compact() && this.frames.visible()) {
			top += Theme.BUTTON_HEIGHT + 3;
		}
		top = this.pairs(canvas, entry, top);
		top = this.textures(canvas, entry, top + 2, limit);
		top = this.command(canvas, entry, top + 3, limit);
		if (entry.model().itemModel() != null) {
			top += 4;
			for (Text line : canvas.wrap(this.ctx.tr("models.note.item_model"), this.width - 5)) {
				DrawUtil.rect(canvas, this.x, top - 1, 1, LINE, Theme.GOLD);
				DrawUtil.text(canvas, line, this.x + 4, top, Theme.GOLD);
				top += LINE;
			}
		}
		canvas.popClip();
		Text hint = this.screen.hint(entry);
		if (hint != null) {
			int hintY = this.bottom() - HINT_LINES * LINE;
			List<Text> lines = canvas.wrap(hint, this.width);
			for (int i = 0; i < Math.min(HINT_LINES, lines.size()); i++) {
				DrawUtil.textClipped(canvas, lines.get(i), this.x, hintY + i * LINE, this.width, Theme.FAINT);
			}
		}
	}

	private int pairs(Canvas canvas, ModelEntry entry, int top) {
		Text[] keys = {this.ctx.tr("models.base_item"), this.ctx.tr("models.item_model"), this.ctx.tr("models.model_data"), this.ctx.tr("models.model")};
		String[] values = {entry.model().item(), entry.model().itemModel(), entry.model().value() == null ? null : String.valueOf(entry.model().value()), entry.model().model().isEmpty() ? null : entry.model().model()};
		int keyWidth = 0;
		for (Text key : keys) {
			keyWidth = Math.max(keyWidth, canvas.textWidth(key));
		}
		keyWidth = Math.min(keyWidth + 6, this.width / 2);
		for (int i = 0; i < keys.length; i++) {
			DrawUtil.textClipped(canvas, keys[i], this.x, top, keyWidth - 4, Theme.LABEL);
			if (values[i] == null) {
				DrawUtil.textClipped(canvas, this.ctx.tr("models.value.none"), this.x + keyWidth, top, this.width - keyWidth, Theme.DIM);
			} else {
				DrawUtil.textClipped(canvas, values[i], this.x + keyWidth, top, this.width - keyWidth, Theme.TEXT);
			}
			top += LINE + 1;
		}
		return top;
	}

	private int textures(Canvas canvas, ModelEntry entry, int top, int limit) {
		ModelTextures textures = this.screen.textures();
		if (textures == null) {
			DrawUtil.textClipped(canvas, this.screen.checking(), this.x, top, this.width, Theme.FAINT);
			return top + LINE + 1;
		}
		List<ModelTexture> used = textures.textures(entry.model());
		if (used.isEmpty()) {
			return top;
		}
		String memory = NbtFileUtil.size(textures.memory(entry.model()));
		int memoryWidth = canvas.textWidth(memory);
		DrawUtil.textClipped(canvas, this.ctx.tr("models.textures", used.size()), this.x, top, this.width - memoryWidth - 4, Theme.LABEL);
		DrawUtil.text(canvas, memory, this.right() - memoryWidth, top, Theme.FAINT);
		top += LINE + 1;
		int budget = Math.max(2, (limit - top - COMMAND_ROOM) / (LINE + 1));
		for (int i = 0; i < used.size(); i++) {
			ModelTexture texture = used.get(i);
			List<String> twins = textures.twins(texture.id());
			int lines = twins.isEmpty() ? 1 : 2;
			if (budget - lines < (i < used.size() - 1 ? 1 : 0)) {
				DrawUtil.textClipped(canvas, this.ctx.tr("models.textures.more", used.size() - i), this.x + 4, top, this.width - 4, Theme.FAINT);
				return top + LINE + 1;
			}
			budget -= lines;
			Set<ModelFlag> flags = textures.flags(texture);
			ModelFlag first = flags.isEmpty() ? null : flags.iterator().next();
			int color = first == null || first == ModelFlag.ANIMATED ? Theme.FAINT : first.color();
			Text size = texture.found() ? Text.literal(texture.width() + "×" + texture.height()) : this.ctx.tr("models.flag.missing");
			int sizeWidth = canvas.textWidth(size);
			DrawUtil.textClipped(canvas, texture.label(), this.x + 4, top, this.width - sizeWidth - 8, flags.contains(ModelFlag.ANIMATED) ? Theme.AQUA : Theme.TEXT);
			DrawUtil.text(canvas, size, this.right() - sizeWidth, top, color);
			top += LINE + 1;
			if (!twins.isEmpty()) {
				String twin = ItemModelUtil.textureName(twins.get(0)) + (twins.size() > 1 ? " +" + (twins.size() - 1) : "");
				DrawUtil.textClipped(canvas, this.ctx.tr("models.texture.same", twin), this.x + 8, top, this.width - 8, ModelFlag.DUPLICATE.color());
				top += LINE + 1;
			}
		}
		return top;
	}

	private int command(Canvas canvas, ModelEntry entry, int top, int limit) {
		List<Text> lines = TextWrapUtil.wrap(canvas, Text.literal("/" + this.screen.giveCommand(entry)), this.width - 8);
		int room = (limit - top - 5) / LINE;
		if (room < 1) {
			return top;
		}
		int count = Math.min(lines.size(), Math.min(room, 4));
		int height = count * LINE + 5;
		DrawUtil.field(canvas, this.x, top, this.width, height, Theme.FIELD_BORDER_READ_ONLY);
		for (int i = 0; i < count; i++) {
			DrawUtil.text(canvas, lines.get(i), this.x + 4, top + 3 + i * LINE, Theme.FIELD_TEXT);
		}
		return top + height;
	}
}
