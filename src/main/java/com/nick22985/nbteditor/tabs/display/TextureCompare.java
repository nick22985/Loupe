package com.nick22985.nbteditor.tabs.display;

import com.nick22985.lib.data.PackModel;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.PixelImage;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.WidgetGroup;
import com.nick22985.lib.ui.widget.Dropdown;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.PixelImageUtil;
import com.nick22985.nbteditor.api.util.NbtFileUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class TextureCompare extends WidgetGroup {
	private static final int LINE = 9;
	private static final int GAP = 6;
	private static final int CELL_MIN = 150;
	private static final int IMAGE = 64;
	private static final int CELL_LINES = 4;
	private static final int CHECKER = 4;
	private static final int HEADER_LINES = 3;

	private final ModuleContext ctx;
	private final ModelTextures textures;
	private final Dropdown<ModelTexture> picker;
	private final Map<String, PixelImage> images = new HashMap<>();
	private ModelTexture texture;
	private List<ModelTexture> group = List.of();
	private int scroll;
	private Runnable onShow = () -> {
	};

	public TextureCompare(ModuleContext ctx, ModelTextures textures, List<ModelTexture> picks) {
		this.ctx = ctx;
		this.textures = textures;
		this.texture = picks.get(0);
		this.picker = this.add(new Dropdown<>(picks, this.texture, texture -> Text.literal(texture.label()), this::show));
		this.picker.visible(picks.size() > 1);
		this.show(this.texture);
	}

	public ModelTexture texture() {
		return this.texture;
	}

	public List<ModelTexture> group() {
		return this.group;
	}

	public void show(ModelTexture texture) {
		this.texture = texture;
		this.scroll = 0;
		List<ModelTexture> out = new ArrayList<>();
		out.add(texture);
		for (String id : this.textures.twins(texture.id())) {
			ModelTexture twin = this.textures.texture(id);
			if (twin != null) {
				out.add(twin);
			}
		}
		this.group = List.copyOf(out);
		this.onShow.run();
	}

	public void onShow(Runnable onShow) {
		this.onShow = onShow;
	}

	@Override
	protected void onLayout() {
		this.picker.bounds(this.x, this.y, this.width, Theme.BUTTON_HEIGHT);
	}

	private int headerHeight() {
		return (this.picker.visible() ? Theme.BUTTON_HEIGHT + GAP : 0) + HEADER_LINES * (LINE + 1) + GAP;
	}

	private int top() {
		return this.y + this.headerHeight();
	}

	public int fit(int width, int most) {
		int rows = (this.group.size() + this.columns(width) - 1) / this.columns(width);
		return Math.min(most, this.headerHeight() + rows * (this.cellHeight() + GAP) - GAP);
	}

	private int columns() {
		return this.columns(this.width);
	}

	private int columns(int width) {
		return Math.max(1, (width + GAP) / (CELL_MIN + GAP));
	}

	private int cellWidth() {
		int columns = this.columns();
		return (this.width - (columns - 1) * GAP) / columns;
	}

	private int cellHeight() {
		return IMAGE + 4 + CELL_LINES * (LINE + 1);
	}

	private int visibleRows() {
		int room = this.bottom() - this.top() + GAP;
		int rows = room / (this.cellHeight() + GAP);
		return Math.max(1, rows >= this.rows() ? rows : (room - LINE) / (this.cellHeight() + GAP));
	}

	private int rows() {
		return (this.group.size() + this.columns() - 1) / this.columns();
	}

	@Override
	protected void renderBackground(Canvas canvas, int mouseX, int mouseY, float delta) {
		int headerY = this.picker.visible() ? this.y + Theme.BUTTON_HEIGHT + GAP : this.y;
		long size = this.texture.bytes();
		DrawUtil.textClipped(canvas, this.ctx.tr("models.compare.same", this.group.size(), NbtFileUtil.size(size)), this.x, headerY, this.width, Theme.TEXT);
		DrawUtil.textClipped(canvas, this.ctx.tr("models.compare.how"), this.x, headerY + LINE + 1, this.width, Theme.FAINT);
		DrawUtil.textClipped(canvas, this.ctx.tr("models.compare.extra", NbtFileUtil.size(size * (this.group.size() - 1))), this.x, headerY + (LINE + 1) * 2, this.width, Theme.FAINT);
		int columns = this.columns();
		int cellWidth = this.cellWidth();
		int start = this.scroll * columns;
		int end = Math.min(this.group.size(), start + this.visibleRows() * columns);
		for (int i = start; i < end; i++) {
			int cellX = this.x + (i - start) % columns * (cellWidth + GAP);
			int cellY = this.top() + (i - start) / columns * (this.cellHeight() + GAP);
			this.cell(canvas, this.group.get(i), cellX, cellY, cellWidth, i == 0);
		}
		int hidden = this.group.size() - end + start;
		if (hidden > 0) {
			DrawUtil.textRight(canvas, this.ctx.tr("models.compare.scroll", hidden), this.right(), this.bottom() - LINE, Theme.FAINT);
		}
	}

	private void cell(Canvas canvas, ModelTexture texture, int cellX, int cellY, int cellWidth, boolean own) {
		DrawUtil.well(canvas, cellX, cellY, cellWidth, IMAGE);
		PixelImage image = this.image(texture.id());
		if (image == null) {
			DrawUtil.textClipped(canvas, this.ctx.tr("models.compare.unreadable"), cellX + 4, cellY + (IMAGE - LINE) / 2, cellWidth - 8, Theme.RED);
		} else {
			double fit = Math.min((cellWidth - 4) / (double) image.width(), (IMAGE - 4) / (double) image.height());
			double scale = fit >= 1 ? Math.floor(fit) : fit;
			int drawWidth = Math.max(1, (int) (image.width() * scale));
			int drawHeight = Math.max(1, (int) (image.height() * scale));
			int drawX = cellX + (cellWidth - drawWidth) / 2;
			int drawY = cellY + (IMAGE - drawHeight) / 2;
			DrawUtil.checkerboard(canvas, drawX, drawY, drawWidth, drawHeight, Math.max(CHECKER, (int) scale));
			canvas.image(image, drawX, drawY, drawX + drawWidth, drawY + drawHeight);
		}
		if (own) {
			DrawUtil.outline(canvas, cellX, cellY, cellWidth, IMAGE, Theme.YELLOW);
		}
		int line = cellY + IMAGE + 4;
		DrawUtil.textClipped(canvas, texture.label(), cellX, line, cellWidth, own ? Theme.YELLOW : Theme.TEXT);
		line += LINE + 1;
		DrawUtil.textClipped(canvas, texture.pack().isEmpty() ? "-" : texture.pack(), cellX, line, cellWidth, Theme.FAINT);
		line += LINE + 1;
		DrawUtil.textClipped(canvas, texture.width() + "×" + texture.height() + ", " + NbtFileUtil.size(texture.bytes()), cellX, line, cellWidth, Theme.FAINT);
		line += LINE + 1;
		List<PackModel> users = this.textures.users(texture.id());
		Text used = users.isEmpty() ? this.ctx.tr("models.compare.unused")
			: users.size() == 1 ? this.ctx.tr("models.compare.used", users.get(0).label()) : this.ctx.tr("models.compare.used.more", users.get(0).label(), users.size() - 1);
		DrawUtil.textClipped(canvas, used, cellX, line, cellWidth, Theme.LABEL);
	}

	private PixelImage image(String id) {
		if (!this.images.containsKey(id)) {
			this.images.put(id, PixelImageUtil.decode(this.ctx.client().resources().bytes(id)));
		}
		return this.images.get(id);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
		int most = Math.max(0, this.rows() - this.visibleRows());
		if (deltaY == 0 || most == 0 || mouseY < this.top()) {
			return false;
		}
		this.scroll = Math.max(0, Math.min(most, this.scroll + (deltaY > 0 ? -1 : 1)));
		return true;
	}

	public void close() {
		for (PixelImage image : this.images.values()) {
			if (image != null) {
				image.close();
			}
		}
		this.images.clear();
	}
}
