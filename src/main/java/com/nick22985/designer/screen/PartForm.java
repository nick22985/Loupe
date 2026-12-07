package com.nick22985.designer.screen;

import com.nick22985.designer.model.FieldSpec;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.model.PartKind;
import com.nick22985.designer.template.TemplateUtil;
import com.nick22985.designer.util.PartFieldUtil;
import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.Widget;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.Checkbox;
import com.nick22985.lib.ui.widget.Dropdown;
import com.nick22985.lib.ui.widget.FormGrid;
import com.nick22985.lib.ui.widget.Label;
import com.nick22985.lib.ui.widget.NumberField;
import com.nick22985.lib.ui.widget.RichTextField;
import com.nick22985.lib.ui.widget.RichToolbar;
import com.nick22985.lib.ui.widget.ScrollPanel;
import com.nick22985.lib.ui.widget.TextArea;
import com.nick22985.lib.ui.widget.TextField;
import com.nick22985.lib.util.LegacyTextUtil;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PartForm {
	private static final int LABEL_WIDTH = 84;
	private static final int MULTILINE_HEIGHT = 40;
	private static final int LINES_HEIGHT = 52;
	private static final int DATA_HEIGHT = 140;
	private static final int HINT_HEIGHT = 120;
	private static final int COLOR = 0xFFFFFF;
	private static final Set<String> MULTILINE = Set.of("contents", "description", "content");

	private final ModuleContext ctx;
	private final ScrollPanel panel;
	private final RichToolbar toolbar;
	private final Runnable onChange;
	private final BiConsumer<Part, String> onCompose;
	private final BooleanSupplier templated;
	private Part part;
	private String checked;
	private Text status = Text.EMPTY;

	public PartForm(ModuleContext ctx, ScrollPanel panel, RichToolbar toolbar, Runnable onChange, BiConsumer<Part, String> onCompose, BooleanSupplier templated) {
		this.ctx = ctx;
		this.panel = panel;
		this.toolbar = toolbar;
		this.onChange = onChange;
		this.onCompose = onCompose;
		this.templated = templated;
	}

	public void show(Part part) {
		boolean same = part == this.part;
		int scroll = this.panel.scroll();
		this.part = part;
		this.panel.clear();
		FormGrid grid = this.panel.add(new FormGrid());
		grid.bounds(this.panel.contentX(), this.panel.contentY(), this.panel.contentWidth(), 0);
		grid.labelWidth(LABEL_WIDTH);
		RichTextField first = null;
		for (FieldSpec spec : part.kind().fields()) {
			if (!spec.visible().test(part) || PartFieldUtil.TEMPLATE_KEYS.contains(spec.key()) && !this.templated.getAsBoolean()) {
				continue;
			}
			if (part.kind() == PartKind.DATA && "json".equals(spec.key()) && !part.bool("enabled")) {
				continue;
			}
			Widget widget = this.widget(part, spec);
			Text label = this.label(part, spec);
			switch (spec.type()) {
				case BOOL:
					grid.row(null, widget);
					break;
				case LINES:
					grid.row(label, widget, part.kind() == PartKind.DATA ? DATA_HEIGHT : LINES_HEIGHT);
					break;
				case TEXT:
				case LEGACY:
					grid.row(label, widget, MULTILINE.contains(spec.key()) ? MULTILINE_HEIGHT : Theme.FIELD_HEIGHT);
					if (first == null) {
						first = (RichTextField) widget;
					}
					break;
				default:
					grid.row(label, widget);
					break;
			}
		}
		if (part.kind() == PartKind.DATA) {
			if (part.bool("enabled")) {
				grid.row(null, new Label(this::status).wrap(true), Theme.FIELD_HEIGHT);
			}
			grid.row(null, new Label(this.ctx.tr("template.hint")).wrap(true).color(Theme.FAINT), HINT_HEIGHT);
		} else if (part.kind() == PartKind.MESSAGE) {
			grid.row(null, new Button(this.ctx.tr("composer.open"), () -> this.onCompose.accept(part, "contents"))).tooltip(this.ctx.tr("composer.open.tooltip"));
		} else if (part.kind() == PartKind.BUTTON || part.kind() == PartKind.EXIT) {
			grid.row(null, new Button(this.ctx.tr("composer.open"), () -> this.onCompose.accept(part, "label"))).tooltip(this.ctx.tr("composer.open.label"));
		}
		grid.size(this.panel.contentWidth(), grid.preferredHeight());
		this.panel.scroll(same ? scroll : 0);
		this.toolbar.visible(first != null);
		if (first != null) {
			this.toolbar.target(first);
		}
	}

	private Text status() {
		String json = this.part == null ? "" : this.part.string("json");
		if (!json.equals(this.checked)) {
			this.checked = json;
			try {
				TemplateUtil.data(json);
				this.status = this.ctx.tr("template.ok").withStyle(Style.EMPTY.withColor(Theme.GREEN & COLOR));
			} catch (JsonException e) {
				this.status = this.ctx.tr("template.error", e.getMessage()).withStyle(Style.EMPTY.withColor(Theme.RED & COLOR));
			}
		}
		return this.status;
	}

	private Text label(Part part, FieldSpec spec) {
		if ("value".equals(spec.key())) {
			return this.ctx.tr("field.value." + part.string("action").replace('/', '_'));
		}
		if ("payload".equals(spec.key()) && part.is("action", "dynamic/custom")) {
			return this.ctx.tr("field.additions");
		}
		return this.ctx.tr("field." + spec.key());
	}

	private Widget widget(Part part, FieldSpec spec) {
		String key = spec.key();
		switch (spec.type()) {
			case TEXT: {
				RichTextField field = new RichTextField(MULTILINE.contains(key));
				field.value(part.text(key));
				field.onChange(() -> this.set(part, spec, field.value()));
				field.onCaret(() -> this.target(field));
				return field;
			}
			case LEGACY: {
				RichTextField field = new RichTextField(MULTILINE.contains(key));
				field.value(LegacyTextUtil.parse(part.string(key)));
				field.pasteParser(input -> input.indexOf('§') >= 0 ? LegacyTextUtil.parse(input) : null);
				field.copyFormatter(LegacyTextUtil::toLegacy);
				field.onChange(() -> this.set(part, spec, LegacyTextUtil.toLegacy(field.value())));
				field.onCaret(() -> this.target(field));
				return field;
			}
			case INT:
				return new NumberField(true, part.integer(key)).onValue(value -> this.set(part, spec, (int) value));
			case DECIMAL:
				return new NumberField(false, part.decimal(key)).onValue(value -> this.set(part, spec, value));
			case BOOL:
				return new Checkbox(this.ctx.tr("field." + key), part.bool(key), value -> this.set(part, spec, value));
			case CHOICE:
				return new Dropdown<>(spec.choices(), part.string(key), Text::literal, value -> this.set(part, spec, value));
			case LINES:
				return new TextArea().value(part.string(key)).onChange(value -> this.set(part, spec, value));
			default:
				return new TextField(part.string(key)).onChange(value -> this.set(part, spec, value));
		}
	}

	private void target(RichTextField field) {
		if (field.focused()) {
			this.toolbar.target(field);
		}
	}

	private void set(Part part, FieldSpec spec, Object value) {
		part.set(spec.key(), value);
		if (spec.rebuilds()) {
			this.show(part);
		}
		this.onChange.run();
	}
}
