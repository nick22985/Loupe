package com.nick22985.designer.screen;

import com.nick22985.designer.model.Design;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.model.PartGroup;
import com.nick22985.designer.model.PartKind;
import com.nick22985.designer.util.ExportUtil;
import com.nick22985.designer.util.PartFieldUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.nbt.CompoundTag;
import com.nick22985.lib.nbt.SnbtDialect;
import com.nick22985.lib.nbt.SnbtException;
import com.nick22985.lib.platform.GameItem;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.SnbtUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class DialogPainter {
	public static final int WIDTH = 330;
	private static final int BAR = 33;
	private static final int SPACING = 10;
	private static final int BUTTON = 20;
	private static final int MESSAGE_PADDING = 4;
	private static final int GRID_SPACING = 2;
	private static final int FOOTER_GAP = 8;
	private static final int MARGIN = 8;
	private static final int BACKGROUND = 0xFF1C1C1C;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int FIELD = 0xFF000000;
	private static final int FIELD_BORDER = 0xFFA0A0A0;
	private static final int CHECK = 0xFF8B8B8B;

	private final ModuleContext ctx;
	private final Map<String, GameItem> items = new HashMap<>();
	private int content = Integer.MAX_VALUE / 4;

	public DialogPainter(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public int width(Design design) {
		int widest = 0;
		List<Part> parts = new ArrayList<>(design.parts(PartGroup.BODY));
		parts.addAll(design.parts(PartGroup.INPUT));
		for (Part part : parts) {
			if (part.kind() == PartKind.ITEM) {
				widest = Math.max(widest, part.integer("width") + (part.text("description").isEmpty() ? 0 : 2 + part.integer("description_width")));
			} else if (part.kind().field("width") != null) {
				widest = Math.max(widest, part.integer("width"));
			}
		}
		if (design.dialog().is("type", "multi_action")) {
			List<Part> buttons = design.parts(PartGroup.BUTTON);
			int perRow = Math.max(1, design.dialog().integer("columns"));
			for (int start = 0; start < buttons.size(); start += perRow) {
				int total = -GRID_SPACING;
				for (Part button : buttons.subList(start, Math.min(buttons.size(), start + perRow))) {
					total += button.integer("width") + GRID_SPACING;
				}
				widest = Math.max(widest, total);
			}
		}
		return Math.max(WIDTH, widest + MARGIN * 2);
	}

	public int paint(Canvas canvas, Design design, int x, int y, int width, int viewHeight, List<PreviewHit> hits) {
		Part root = design.dialog();
		String type = root.string("type");
		int centerX = x + width / 2;
		canvas.fill(x, y, x + width, y + Math.max(viewHeight, BAR * 3), BACKGROUND);
		Text title = root.text("title");
		int titleWidth = canvas.textWidth(title);
		canvas.text(title, centerX - titleWidth / 2, y + (BAR - 8) / 2, TEXT, true);
		hits.add(new PreviewHit(x, y, width, BAR, root));
		DrawUtil.separator(canvas, x, y + BAR - 2, width);
		int start = y + BAR + SPACING;
		int cursor = start;
		canvas.pushClip(x, start, width, this.content);
		for (Part part : design.parts(PartGroup.BODY)) {
			cursor = this.body(canvas, part, centerX, cursor, width, hits) + SPACING;
		}
		for (Part part : design.parts(PartGroup.INPUT)) {
			cursor = this.input(canvas, part, centerX, cursor, hits) + SPACING;
		}
		List<Part> buttons = design.parts(PartGroup.BUTTON);
		if ("multi_action".equals(type)) {
			cursor = this.grid(canvas, buttons, root.integer("columns"), centerX, cursor, hits) + SPACING;
		} else if ("server_links".equals(type) || "dialog_list".equals(type)) {
			List<Part> placeholders = new ArrayList<>();
			for (Text label : this.placeholders(root)) {
				placeholders.add(new Part(PartKind.BUTTON).set("label", label).set("width", root.integer("button_width")));
			}
			cursor = this.grid(canvas, placeholders, root.integer("columns"), centerX, cursor, new ArrayList<>()) + SPACING;
		}
		canvas.popClip();
		this.content = Math.max(0, cursor - SPACING - start);
		int footer = Math.max(cursor - SPACING + FOOTER_GAP, y + viewHeight - BAR);
		DrawUtil.separator(canvas, x, footer, width);
		int buttonY = footer + 2 + (BAR - 2 - BUTTON) / 2;
		if ("notice".equals(type)) {
			Part action = buttons.isEmpty() ? new Part(PartKind.BUTTON).set("label", Text.translatable("gui.ok")) : buttons.get(0);
			int buttonWidth = action.integer("width");
			this.button(canvas, action, centerX - buttonWidth / 2, buttonY, buttonWidth, buttons.isEmpty() ? null : hits);
		} else if ("confirmation".equals(type)) {
			Part yes = buttons.isEmpty() ? new Part(PartKind.BUTTON).set("label", Text.translatable("gui.yes")) : buttons.get(0);
			Part no = buttons.size() < 2 ? new Part(PartKind.BUTTON).set("label", Text.translatable("gui.no")) : buttons.get(1);
			int total = yes.integer("width") + FOOTER_GAP + no.integer("width");
			int left = centerX - total / 2;
			this.button(canvas, yes, left, buttonY, yes.integer("width"), buttons.isEmpty() ? null : hits);
			this.button(canvas, no, left + yes.integer("width") + FOOTER_GAP, buttonY, no.integer("width"), buttons.size() < 2 ? null : hits);
		} else if (design.usesExit()) {
			int buttonWidth = design.exit().integer("width");
			this.button(canvas, design.exit(), centerX - buttonWidth / 2, buttonY, buttonWidth, hits);
		}
		return footer + BAR - y;
	}

	private List<Text> placeholders(Part root) {
		List<Text> labels = new ArrayList<>();
		if (root.is("type", "server_links")) {
			labels.add(this.ctx.tr("preview.link", 1));
			labels.add(this.ctx.tr("preview.link", 2));
			return labels;
		}
		for (String id : root.string("dialogs").split("[,\\s]+")) {
			if (!id.isEmpty()) {
				labels.add(Text.literal(id));
			}
		}
		return labels;
	}

	private int body(Canvas canvas, Part part, int centerX, int top, int width, List<PreviewHit> hits) {
		if (part.kind() == PartKind.MESSAGE) {
			int wrap = Math.max(16, part.integer("width"));
			List<Text> lines = canvas.wrap(part.text("contents"), Math.max(8, wrap - MESSAGE_PADDING * 2));
			int line = top + MESSAGE_PADDING;
			int widest = 0;
			for (Text text : lines) {
				int span = canvas.textWidth(text);
				widest = Math.max(widest, span);
				canvas.text(text, centerX - span / 2, line, TEXT, true);
				line += canvas.lineHeight();
			}
			int counted = widest > 0 ? canvas.wrap(part.text("contents"), widest).size() : lines.size();
			int height = Math.max(1, Math.max(lines.size(), counted)) * canvas.lineHeight() + MESSAGE_PADDING * 2;
			hits.add(new PreviewHit(centerX - wrap / 2, top, wrap, height, part));
			return top + height;
		}
		int boxWidth = Math.max(16, part.integer("width"));
		int boxHeight = Math.max(16, part.integer("height"));
		List<Text> description = part.text("description").isEmpty() ? List.of() : canvas.wrap(part.text("description"), Math.max(16, part.integer("description_width")));
		int descriptionWidth = 0;
		for (Text line : description) {
			descriptionWidth = Math.max(descriptionWidth, canvas.textWidth(line));
		}
		int total = boxWidth + (description.isEmpty() ? 0 : 2 + descriptionWidth);
		int left = centerX - total / 2;
		int height = Math.max(boxHeight, description.size() * canvas.lineHeight());
		GameItem stack = this.item(part.string("item"), Math.max(1, part.integer("count")), part.string("components"));
		if (stack != null) {
			canvas.item(stack, left + (boxWidth - 16) / 2, top + (boxHeight - 16) / 2, 1.0F, part.bool("show_decorations"));
		}
		int line = top + Math.max(0, (height - description.size() * canvas.lineHeight()) / 2);
		for (Text text : description) {
			canvas.text(text, left + boxWidth + 2, line, TEXT, true);
			line += canvas.lineHeight();
		}
		hits.add(new PreviewHit(left, top, total, height, part));
		return top + height;
	}

	private GameItem item(String id, int count, String components) {
		return this.items.computeIfAbsent(id + "*" + count + components, key -> this.stack(id, count, components));
	}

	private GameItem stack(String id, int count, String components) {
		if (!this.ctx.client().items().isItem(id)) {
			return null;
		}
		if (!components.isBlank()) {
			try {
				CompoundTag tag = new CompoundTag();
				tag.putString("id", id);
				tag.putInt("count", count);
				tag.put("components", SnbtUtil.parseCompound(components, SnbtDialect.MODERN));
				return this.ctx.client().items().fromTag(tag);
			} catch (SnbtException | RuntimeException ignored) {
			}
		}
		return this.ctx.client().items().of(id, count);
	}

	private int input(Canvas canvas, Part part, int centerX, int top, List<PreviewHit> hits) {
		Text label = part.text("label");
		int width = Math.max(16, part.integer("width"));
		int left = centerX - width / 2;
		switch (part.kind()) {
			case TEXT_INPUT: {
				int cursor = top;
				if (part.bool("label_visible")) {
					canvas.text(label, left, cursor, TEXT, true);
					cursor += canvas.lineHeight() + 2;
				}
				int height = BUTTON;
				if (part.bool("multiline")) {
					height = part.integer("height") > 0 ? part.integer("height") : Math.max(1, part.integer("max_lines") > 0 ? Math.min(part.integer("max_lines"), 4) : 4) * canvas.lineHeight() + 8;
				}
				canvas.fill(left, cursor, left + width, cursor + height, FIELD_BORDER);
				canvas.fill(left + 1, cursor + 1, left + width - 1, cursor + height - 1, FIELD);
				DrawUtil.textClipped(canvas, part.string("initial"), left + 4, cursor + (part.bool("multiline") ? 4 : (height - 8) / 2), width - 8, 0xFFE0E0E0);
				hits.add(new PreviewHit(left, top, width, cursor + height - top, part));
				return cursor + height;
			}
			case BOOLEAN_INPUT: {
				int labelWidth = canvas.textWidth(label);
				int total = 17 + 4 + labelWidth;
				int boxLeft = centerX - total / 2;
				canvas.fill(boxLeft, top, boxLeft + 17, top + 17, CHECK);
				canvas.fill(boxLeft + 1, top + 1, boxLeft + 16, top + 16, FIELD);
				if (part.bool("initial")) {
					canvas.text("✔", boxLeft + 5, top + 5, TEXT, true);
				}
				canvas.text(label, boxLeft + 21, top + 5, 0xFFE0E0E0, true);
				hits.add(new PreviewHit(boxLeft, top, total, 17, part));
				return top + 17;
			}
			case OPTION_INPUT: {
				List<String> options = PartFieldUtil.lines(part.string("options"));
				String shown = "";
				for (String option : options) {
					if (shown.isEmpty() || PartFieldUtil.optionId(option).equals(part.string("initial"))) {
						shown = option;
					}
				}
				String display = PartFieldUtil.optionDisplay(shown);
				Text value = display == null ? Text.literal(PartFieldUtil.optionId(shown)) : PartFieldUtil.optionText(display);
				Text text = part.bool("label_visible") ? Text.translatable("options.generic_value", label, value) : value;
				canvas.button(left, top, width, BUTTON, false, true);
				this.centered(canvas, text, centerX, top, width, TEXT);
				hits.add(new PreviewHit(left, top, width, BUTTON, part));
				return top + BUTTON;
			}
			default: {
				double start = part.decimal("start");
				double end = part.decimal("end");
				double value = start;
				try {
					if (!part.string("initial").isBlank()) {
						value = Double.parseDouble(part.string("initial").strip());
					}
				} catch (NumberFormatException ignored) {
				}
				double progress = end == start ? 0 : Math.max(0, Math.min(1, (value - start) / (end - start)));
				canvas.button(left, top, width, BUTTON, false, false);
				int handle = left + (int) Math.round(progress * (width - 8));
				canvas.button(handle, top, 8, BUTTON, false, true);
				Text text = Text.translatable(part.string("label_format"), label, Text.literal(ExportUtil.number(value)));
				this.centered(canvas, text, centerX, top, width, TEXT);
				hits.add(new PreviewHit(left, top, width, BUTTON, part));
				return top + BUTTON;
			}
		}
	}

	private int grid(Canvas canvas, List<Part> buttons, int columns, int centerX, int top, List<PreviewHit> hits) {
		int perRow = Math.max(1, columns);
		int cursor = top;
		for (int start = 0; start < buttons.size(); start += perRow) {
			List<Part> row = buttons.subList(start, Math.min(buttons.size(), start + perRow));
			int total = -GRID_SPACING;
			for (Part button : row) {
				total += button.integer("width") + GRID_SPACING;
			}
			int left = centerX - total / 2;
			for (Part button : row) {
				this.button(canvas, button, left, cursor, button.integer("width"), hits);
				left += button.integer("width") + GRID_SPACING;
			}
			cursor += BUTTON + GRID_SPACING;
		}
		return buttons.isEmpty() ? top - SPACING : cursor - GRID_SPACING;
	}

	private void button(Canvas canvas, Part part, int x, int y, int width, List<PreviewHit> hits) {
		canvas.button(x, y, width, BUTTON, false, true);
		this.centered(canvas, part.text("label"), x + width / 2, y, width, TEXT);
		if (hits != null) {
			hits.add(new PreviewHit(x, y, width, BUTTON, part));
		}
	}

	private void centered(Canvas canvas, Text text, int centerX, int y, int width, int color) {
		Text shown = canvas.textWidth(text) > width - 8 ? canvas.trimToWidth(text, width - 8) : text;
		canvas.text(shown, centerX - canvas.textWidth(shown) / 2, y + (BUTTON - 8) / 2, color, true);
	}
}
