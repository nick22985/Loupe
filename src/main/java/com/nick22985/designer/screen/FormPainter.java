package com.nick22985.designer.screen;

import com.nick22985.designer.model.Design;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.model.PartKind;
import com.nick22985.designer.util.ExportUtil;
import com.nick22985.designer.util.PartFieldUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.LegacyTextUtil;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class FormPainter {
	public static final int WIDTH = 320;
	private static final int PANEL_WIDTH = 290;
	private static final int MARGIN = 12;
	private static final int TITLE = 26;
	private static final int INSET = 8;
	private static final int SPACING = 6;
	private static final int BUTTON = 32;
	private static final int FIELD = 20;
	private static final int ICON = 24;
	private static final int BACKDROP = 0xFF2B2B2B;
	private static final int PANEL = 0xFFC6C6C6;
	private static final int PANEL_LIGHT = 0xFFFFFFFF;
	private static final int PANEL_DARK = 0xFF555555;
	private static final int BORDER = 0xFF000000;
	private static final int TEXT = 0xFF313233;
	private static final int BUTTON_FILL = 0xFFD0D1D4;
	private static final int BUTTON_EDGE = 0xFF58585A;
	private static final int DARK_FIELD = 0xFF313233;
	private static final int PLACEHOLDER = 0xFF8B8B8B;
	private static final int TOGGLE_ON = 0xFF3C8527;
	private static final int TOGGLE_OFF = 0xFF8B8B8B;
	private static final int KNOB = 0xFFF0F0F0;

	private final ModuleContext ctx;

	public FormPainter(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public int paint(Canvas canvas, Design design, int x, int y, int width, int viewHeight, List<PreviewHit> hits) {
		int panelWidth = Math.min(PANEL_WIDTH, width - MARGIN * 2);
		int panelX = x + (width - panelWidth) / 2;
		int panelY = y + MARGIN;
		int bottom = this.layout(canvas, design, panelX, panelY, panelWidth, false, new ArrayList<>());
		canvas.fill(x, y, x + width, y + Math.max(viewHeight, bottom + MARGIN - y), BACKDROP);
		canvas.fill(panelX - 1, panelY - 1, panelX + panelWidth + 1, bottom + 1, BORDER);
		canvas.fill(panelX, panelY, panelX + panelWidth, bottom, PANEL);
		canvas.fill(panelX, panelY, panelX + panelWidth - 1, panelY + 1, PANEL_LIGHT);
		canvas.fill(panelX, panelY, panelX + 1, bottom - 1, PANEL_LIGHT);
		canvas.fill(panelX + 1, bottom - 1, panelX + panelWidth, bottom, PANEL_DARK);
		canvas.fill(panelX + panelWidth - 1, panelY + 1, panelX + panelWidth, bottom, PANEL_DARK);
		this.layout(canvas, design, panelX, panelY, panelWidth, true, hits);
		return bottom + MARGIN - y;
	}

	private int layout(Canvas canvas, Design design, int x, int y, int width, boolean draw, List<PreviewHit> hits) {
		Part root = design.form();
		String type = root.string("type");
		if (draw) {
			Text title = LegacyTextUtil.parse(root.string("title"));
			Text shown = canvas.textWidth(title) > width - 40 ? canvas.trimToWidth(title, width - 40) : title;
			canvas.text(shown, x + (width - canvas.textWidth(shown)) / 2, y + (TITLE - 8) / 2, TEXT, false);
			int close = x + width - 4 - 16;
			canvas.fill(close, y + 5, close + 16, y + 21, BUTTON_EDGE);
			canvas.fill(close + 1, y + 6, close + 15, y + 20, BUTTON_FILL);
			canvas.text("x", close + 5, y + 8, TEXT, false);
			canvas.fill(x + 4, y + TITLE - 1, x + width - 4, y + TITLE, PANEL_DARK);
		}
		hits.add(new PreviewHit(x, y, width, TITLE, root));
		int left = x + INSET;
		int inner = width - INSET * 2;
		int cursor = y + TITLE + SPACING;
		if (!"custom_form".equals(type)) {
			String content = root.string("content");
			if (!content.isEmpty()) {
				int top = cursor;
				cursor = this.wrapped(canvas, LegacyTextUtil.parse(content), left, cursor, inner, draw);
				hits.add(new PreviewHit(left, top, inner, cursor - top, root));
				cursor += SPACING;
			}
		}
		if ("modal".equals(type)) {
			cursor = this.button(canvas, LegacyTextUtil.parse(root.string("button1")), left, cursor, inner, false, draw) + SPACING;
			cursor = this.button(canvas, LegacyTextUtil.parse(root.string("button2")), left, cursor, inner, false, draw) + SPACING;
			hits.add(new PreviewHit(left, cursor - (BUTTON + SPACING) * 2, inner, BUTTON * 2 + SPACING, root));
		} else if ("custom_form".equals(type)) {
			for (Part part : design.formParts()) {
				if (part.kind() == PartKind.FORM_BUTTON) {
					continue;
				}
				int top = cursor;
				cursor = this.element(canvas, part, left, cursor, inner, draw);
				hits.add(new PreviewHit(left, top, inner, cursor - top, part));
				cursor += SPACING;
			}
			int submitWidth = Math.min(inner, 120);
			cursor = this.button(canvas, this.ctx.tr("preview.submit"), left + (inner - submitWidth) / 2, cursor, submitWidth, false, draw, 24) + SPACING;
		} else {
			for (Part part : design.formParts()) {
				if (part.kind() != PartKind.FORM_BUTTON) {
					continue;
				}
				int top = cursor;
				cursor = this.button(canvas, LegacyTextUtil.parse(part.string("text")), left, cursor, inner, !part.is("image_type", "none"), draw);
				hits.add(new PreviewHit(left, top, inner, cursor - top, part));
				cursor += SPACING;
			}
		}
		return cursor - SPACING + INSET;
	}

	private int wrapped(Canvas canvas, Text text, int x, int y, int width, boolean draw) {
		int cursor = y;
		for (Text line : canvas.wrap(text, width)) {
			if (draw) {
				canvas.text(line, x, cursor, TEXT, false);
			}
			cursor += canvas.lineHeight();
		}
		return Math.max(cursor, y + canvas.lineHeight());
	}

	private int button(Canvas canvas, Text label, int x, int y, int width, boolean icon, boolean draw) {
		return this.button(canvas, label, x, y, width, icon, draw, BUTTON);
	}

	private int button(Canvas canvas, Text label, int x, int y, int width, boolean icon, boolean draw, int height) {
		if (draw) {
			canvas.fill(x, y, x + width, y + height, BORDER);
			canvas.fill(x + 1, y + 1, x + width - 1, y + height - 1, BUTTON_EDGE);
			canvas.fill(x + 1, y + 1, x + width - 1, y + height - 3, BUTTON_FILL);
			int textLeft = x + 4;
			int textWidth = width - 8;
			if (icon) {
				DrawUtil.checkerboard(canvas, x + 5, y + (height - 2 - ICON) / 2, ICON, ICON, 4);
				textLeft += ICON + 4;
				textWidth -= ICON + 4;
			}
			List<Text> lines = canvas.wrap(label, Math.max(16, textWidth));
			int shown = Math.min(2, lines.size());
			int lineY = y + (height - 2 - shown * canvas.lineHeight()) / 2 + 1;
			for (int i = 0; i < shown; i++) {
				Text line = lines.get(i);
				canvas.text(line, textLeft + (textWidth - canvas.textWidth(line)) / 2, lineY, TEXT, false);
				lineY += canvas.lineHeight();
			}
		}
		return y + height;
	}

	private int element(Canvas canvas, Part part, int x, int y, int width, boolean draw) {
		Text text = LegacyTextUtil.parse(part.string("text"));
		switch (part.kind()) {
			case LABEL:
				return this.wrapped(canvas, text, x, y, width, draw);
			case INPUT: {
				int cursor = this.wrapped(canvas, text, x, y, width, draw) + 2;
				if (draw) {
					canvas.fill(x, cursor, x + width, cursor + FIELD, DARK_FIELD);
					boolean empty = part.string("default").isEmpty();
					DrawUtil.textClipped(canvas, empty ? part.string("placeholder") : part.string("default"), x + 5, cursor + (FIELD - 8) / 2, width - 10, empty ? PLACEHOLDER : KNOB);
				}
				return cursor + FIELD;
			}
			case TOGGLE: {
				int pillWidth = 26;
				int bottom = Math.max(this.wrapped(canvas, text, x, y + 3, width - pillWidth - 6, draw), y + 14);
				if (draw) {
					int pillX = x + width - pillWidth;
					boolean on = part.bool("default");
					canvas.fill(pillX, y, pillX + pillWidth, y + 14, on ? TOGGLE_ON : TOGGLE_OFF);
					int knobX = on ? pillX + pillWidth - 13 : pillX + 1;
					canvas.fill(knobX, y + 1, knobX + 12, y + 13, KNOB);
				}
				return bottom;
			}
			case DROPDOWN: {
				int cursor = this.wrapped(canvas, text, x, y, width, draw) + 2;
				if (draw) {
					List<String> options = PartFieldUtil.lines(part.string("options"));
					int index = Math.max(0, Math.min(options.size() - 1, part.integer("default")));
					String shown = options.isEmpty() ? "" : options.get(index);
					canvas.fill(x, cursor, x + width, cursor + FIELD, BUTTON_EDGE);
					canvas.fill(x + 1, cursor + 1, x + width - 1, cursor + FIELD - 1, BUTTON_FILL);
					canvas.text(LegacyTextUtil.parse(shown), x + 5, cursor + (FIELD - 8) / 2, TEXT, false);
					canvas.text("▼", x + width - 12, cursor + (FIELD - 8) / 2, TEXT, false);
				}
				return cursor + FIELD;
			}
			case SLIDER: {
				double min = part.decimal("min");
				double max = part.decimal("max");
				double value = Math.max(min, Math.min(max, part.decimal("default")));
				Text label = Text.join(List.of(text, Text.literal(": " + ExportUtil.number(value))));
				int cursor = this.wrapped(canvas, label, x, y, width, draw) + 3;
				double progress = max == min ? 0 : (value - min) / (max - min);
				this.track(canvas, x, cursor, width, progress, 0, draw);
				return cursor + 12;
			}
			default: {
				List<String> steps = PartFieldUtil.lines(part.string("steps"));
				int index = Math.max(0, Math.min(steps.size() - 1, part.integer("default")));
				Text label = steps.isEmpty() ? text : Text.join(List.of(text, Text.literal(": "), LegacyTextUtil.parse(steps.get(index))));
				int cursor = this.wrapped(canvas, label, x, y, width, draw) + 3;
				double progress = steps.size() <= 1 ? 0 : index / (double) (steps.size() - 1);
				this.track(canvas, x, cursor, width, progress, steps.size(), draw);
				return cursor + 12;
			}
		}
	}

	private void track(Canvas canvas, int x, int y, int width, double progress, int ticks, boolean draw) {
		if (!draw) {
			return;
		}
		int knobX = x + (int) Math.round(progress * (width - 8));
		canvas.fill(x, y + 4, x + width, y + 8, DARK_FIELD);
		canvas.fill(x, y + 4, knobX + 4, y + 8, TOGGLE_ON);
		for (int i = 0; ticks > 1 && i < ticks; i++) {
			int tickX = x + 4 + (int) Math.round(i * (width - 8) / (double) (ticks - 1));
			canvas.fill(tickX, y + 9, tickX + 1, y + 12, PANEL_DARK);
		}
		canvas.fill(knobX, y, knobX + 8, y + 12, BORDER);
		canvas.fill(knobX + 1, y + 1, knobX + 7, y + 11, KNOB);
	}
}
