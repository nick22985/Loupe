package com.nick22985.designer.screen;

import com.nick22985.designer.SnippetStore;
import com.nick22985.designer.glyph.Anchor;
import com.nick22985.designer.glyph.Composed;
import com.nick22985.designer.glyph.Composition;
import com.nick22985.designer.glyph.Glyph;
import com.nick22985.designer.glyph.GlyphComposeUtil;
import com.nick22985.designer.glyph.GlyphLibrary;
import com.nick22985.designer.glyph.Layout;
import com.nick22985.designer.glyph.LayoutJsonUtil;
import com.nick22985.designer.glyph.Piece;
import com.nick22985.designer.glyph.Section;
import com.nick22985.designer.model.Part;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.ClickAction;
import com.nick22985.lib.text.ClickEvent;
import com.nick22985.lib.text.HoverEvent;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextColor;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.PanelScreen;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.Checkbox;
import com.nick22985.lib.ui.widget.Dropdown;
import com.nick22985.lib.ui.widget.FormGrid;
import com.nick22985.lib.ui.widget.Label;
import com.nick22985.lib.ui.widget.NumberField;
import com.nick22985.lib.ui.widget.ScrollPanel;
import com.nick22985.lib.ui.widget.TextField;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.LegacyTextUtil;
import com.nick22985.lib.util.ModalUtil;
import com.nick22985.lib.util.TextResolveUtil;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class GlyphComposerScreen extends PanelScreen {
	private static final int MIN_SIDE = 120;
	private static final int MAX_SIDE = 180;
	private static final int SEARCH_WIDTH = 120;
	private static final int LABEL_WIDTH = 44;
	private static final int SMALLEST_SCREEN = 400;
	private static final int TOOLTIP_WIDTH = 200;
	private static final List<String> CLICKS = List.of("none", "run_command", "suggest_command", "open_url", "copy_to_clipboard", "show_dialog", "custom");

	private final ModuleContext ctx;
	private final Part part;
	private final String key;
	private final boolean templated;
	private final Runnable onDone;
	private final SnippetStore snippets;
	private int overshoots;
	private GlyphLibrary library;
	private Composition composition;
	private String font;
	private String search = "";
	private GlyphPalette palette;
	private ComposerCanvas canvas;
	private ScrollPanel properties;

	public GlyphComposerScreen(ModuleContext ctx, Part part, String key, boolean templated, Runnable onDone) {
		super(ctx.tr("composer.title"));
		this.ctx = ctx;
		this.part = part;
		this.key = key;
		this.templated = templated;
		this.onDone = onDone;
		this.snippets = new SnippetStore(ctx.dataDir());
	}

	@Override
	protected void buildPanel() {
		if (this.library == null) {
			this.library = GlyphLibrary.load(this.ctx.client().resources(), this.host());
			this.composition = new Composition(this.library);
			Text current = this.part.text(this.key);
			Layout layout = LayoutJsonUtil.read(this.part.string("layout"), this.library);
			if (!layout.pieces().isEmpty() && GlyphComposeUtil.same(GlyphComposeUtil.write(layout.pieces(), this.library, layout.frame()).text(), current)) {
				this.composition.load(layout);
			} else {
				this.composition.load(current);
			}
			this.overshoots = GlyphComposeUtil.overshoots(current, this.library);
			this.composition.onSelect(this::showProperties);
			this.font = this.library.defaultFont();
		}
		int side = DrawUtil.clamp(this.bodyWidth / 4, MIN_SIDE, MAX_SIDE);
		List<String> fonts = this.library.glyphFonts();
		if (!fonts.contains(this.font)) {
			fonts.add(0, this.font);
		}
		this.add(new Dropdown<>(fonts, this.font, Text::literal, value -> {
			this.font = value;
			this.refreshPalette();
		})).bounds(this.bodyX, this.bodyY, side, Theme.FIELD_HEIGHT);
		TextField search = new TextField(this.search).placeholder(this.ctx.tr("composer.search")).onChange(value -> {
			this.search = value;
			this.refreshPalette();
		});
		this.add(search).bounds(this.bodyX + side + Theme.GAP, this.bodyY, SEARCH_WIDTH, Theme.FIELD_HEIGHT);
		int top = this.bodyY + Theme.FIELD_HEIGHT + Theme.GAP;
		int height = this.bodyY + this.bodyHeight - top;
		this.palette = this.add(new GlyphPalette(this.library, this.composition::armed, this.composition::arm, (glyph, input) -> this.canvas.dropAt(glyph, input)));
		this.palette.bounds(this.bodyX, top, side, height);
		int propertiesX = this.bodyX + this.bodyWidth - side;
		this.properties = this.add(new ScrollPanel());
		this.properties.bounds(propertiesX, top, side, height);
		int canvasX = this.bodyX + side + Theme.GAP;
		this.canvas = this.add(new ComposerCanvas(this.composition, this.palette::dragging));
		this.canvas.bounds(canvasX, top, propertiesX - Theme.GAP - canvasX, height);
		this.footerButton(this.ctx.tr("composer.apply"), this::apply);
		this.footerButton(Text.translatable("gui.cancel"), this::close);
		this.footerButton(this.ctx.tr("composer.text"), this::addText);
		this.footerButton(this.ctx.tr("snippets.open"), this::openSnippets);
		this.add(new Label(this::status).color(Theme.FAINT)).bounds(Theme.PAD + 1, this.footerY + 4, this.footerLeftWidth(), 9).tooltip(this::tooltip);
		this.refreshPalette();
		this.showProperties();
	}

	private void refreshPalette() {
		String query = this.search.trim().toLowerCase(Locale.ROOT).replace("u+", "");
		List<Glyph> glyphs = new ArrayList<>();
		for (Glyph glyph : this.library.bitmaps(this.font)) {
			if (query.isEmpty() || glyph.code().toLowerCase(Locale.ROOT).contains(query) || glyph.file().toLowerCase(Locale.ROOT).contains(query)) {
				glyphs.add(glyph);
			}
		}
		this.palette.glyphs(glyphs);
	}

	private void addText() {
		Piece piece = Piece.text(TextResolveUtil.resolve(this.ctx.tr("composer.text.default"), this.host()), Style.EMPTY, 0, this.composition.lines());
		this.composition.add(piece);
	}

	private void openSnippets() {
		List<String> names = this.snippets.list();
		if (names.isEmpty()) {
			ModalUtil.notice(this, this.ctx.tr("snippets.title"), this.ctx.tr("snippets.empty"));
			return;
		}
		ModalUtil.pick(this, this.ctx.tr("snippets.title"), names, Text::literal, name -> "", this::insertSnippet);
	}

	private void insertSnippet(String name) {
		try {
			Layout layout = this.snippets.load(name, this.library);
			this.composition.insert(layout.pieces(), this.composition.lines());
			this.canvas.fit();
		} catch (IOException e) {
			ModalUtil.error(this, this.ctx.tr("error.title"), Text.literal(String.valueOf(e.getMessage())));
		}
	}

	private void saveSnippet(Piece selected) {
		List<Piece> line = new ArrayList<>();
		int left = Integer.MAX_VALUE;
		for (Piece piece : this.composition.pieces()) {
			if (piece.line() == selected.line()) {
				Piece copy = piece.copy();
				copy.anchor(Anchor.LEFT);
				line.add(copy);
				left = Math.min(left, copy.x());
			}
		}
		for (Piece piece : line) {
			piece.x(piece.x() - left);
			piece.line(0);
		}
		ModalUtil.input(this, this.ctx.tr("snippets.save"), "", name -> name.isBlank() ? this.ctx.tr("snippets.name.empty") : null, name -> {
			try {
				String file = this.snippets.save(name, line);
				this.ctx.client().screens().toast(this.ctx.tr("snippets.title"), this.ctx.tr("snippets.saved", file));
			} catch (IOException e) {
				ModalUtil.error(this, this.ctx.tr("error.title"), Text.literal(String.valueOf(e.getMessage())));
			}
		});
	}

	private void makeStretch(Piece piece) {
		Piece stretch = Piece.stretch(piece.glyph(), piece.style(), piece.x(), piece.line());
		stretch.span(GlyphComposeUtil.visual(piece.glyph(), this.library) * 4);
		int index = this.composition.pieces().indexOf(piece);
		this.composition.pieces().set(index, stretch);
		this.composition.select(stretch);
		this.composition.changed();
	}

	private Button glyphButton(Glyph glyph, boolean optional, Consumer<Glyph> onPick) {
		Text label = glyph == null ? this.ctx.tr("composer.cap.none") : Text.literal(glyph.code());
		Button button = new Button(label, () -> {
			Glyph armed = this.composition.armed();
			if (armed == null && !optional) {
				return;
			}
			onPick.accept(armed);
			this.composition.arm(null);
			this.composition.changed();
			this.showProperties();
		});
		button.tooltip(this.ctx.tr(optional ? "composer.cap.tooltip" : "composer.fill.tooltip"));
		return button;
	}

	public Composition composition() {
		return this.composition;
	}

	public void apply() {
		Composed composed = this.composition.compose();
		this.part.set(this.key, composed.text());
		if ("contents".equals(this.key) && !this.composition.pieces().isEmpty()) {
			this.part.set("width", composed.width());
		}
		this.part.set("layout", this.composition.pieces().isEmpty() ? null : LayoutJsonUtil.write(this.composition.pieces(), this.composition.frame(), this.composition.sections()));
		this.onDone.run();
		this.close();
	}

	private void showProperties() {
		if (this.properties == null) {
			return;
		}
		this.properties.clear();
		Piece piece = this.composition.selected();
		int x = this.properties.contentX();
		int width = this.properties.contentWidth();
		FormGrid grid = this.properties.add(new FormGrid());
		grid.bounds(x, this.properties.contentY(), width, 0);
		grid.labelWidth(LABEL_WIDTH);
		if (piece == null) {
			grid.row(this.ctx.tr("composer.field.frame"), new NumberField(true, this.composition.frame()).range(0, GlyphComposeUtil.MAX_WIDTH).onValue(value -> {
				this.composition.frame((int) value);
				this.canvas.fit();
			})).tooltip(this.ctx.tr("composer.frame.tooltip"));
			grid.row(null, new Button(this.ctx.tr("composer.clear"), () -> {
				this.composition.clear();
				this.canvas.fit();
			}));
			grid.size(width, grid.preferredHeight());
			int top = grid.y() + grid.height() + Theme.GAP;
			Label hint = this.properties.add(new Label(this.ctx.tr("composer.hint")).color(Theme.LABEL).wrap(true));
			hint.bounds(x, top, width, Math.max(9, this.properties.y() + this.properties.height() - ScrollPanel.PADDING - top));
			return;
		}
		if (piece.isGlyph()) {
			grid.row(null, new Label(Text.literal(piece.glyph().code() + "  " + piece.glyph().font())).color(Theme.LABEL));
		} else if (piece.isText()) {
			grid.row(this.ctx.tr("composer.field.text"), new TextField(piece.text()).onChange(value -> {
				piece.text(value);
				this.composition.changed();
			}));
			grid.row(this.ctx.tr("composer.field.wrap"), new NumberField(true, piece.wrap()).range(0, GlyphComposeUtil.MAX_WIDTH).onValue(value -> {
				piece.wrap((int) value);
				this.composition.changed();
			})).tooltip(this.ctx.tr("composer.wrap.tooltip"));
		} else {
			grid.row(this.ctx.tr("composer.field.label"), new TextField(LegacyTextUtil.toLegacy(piece.label())).placeholder(this.ctx.tr("composer.label.placeholder")).onChange(value -> {
				piece.label(LegacyTextUtil.parse(value));
				this.composition.changed();
			}));
			grid.row(this.ctx.tr("composer.field.span"), new NumberField(true, piece.span()).range(0, GlyphComposeUtil.MAX_WIDTH).onValue(value -> {
				piece.span((int) value);
				this.composition.changed();
			})).tooltip(this.ctx.tr("composer.span.tooltip"));
			grid.row(this.ctx.tr("composer.field.pad"), new NumberField(true, piece.pad()).range(0, 64).onValue(value -> {
				piece.pad((int) value);
				this.composition.changed();
			}));
			grid.row(this.ctx.tr("composer.field.left"), this.glyphButton(piece.capLeft(), true, piece::capLeft));
			grid.row(this.ctx.tr("composer.field.fill"), this.glyphButton(piece.glyph(), false, piece::glyph));
			grid.row(this.ctx.tr("composer.field.right"), this.glyphButton(piece.capRight(), true, piece::capRight));
		}
		grid.row(this.ctx.tr("composer.field.x"), new NumberField(true, piece.x()).onValue(value -> {
			piece.x((int) value);
			this.composition.moved(piece);
			this.composition.changed();
		}));
		grid.row(this.ctx.tr("composer.field.anchor"), new Dropdown<>(Arrays.asList(Anchor.values()), piece.anchor(), anchor -> this.ctx.tr("composer.anchor." + anchor.id()), anchor -> {
			this.composition.anchor(piece, anchor);
			this.canvas.fit();
			this.showProperties();
		})).tooltip(this.ctx.tr("composer.anchor.tooltip"));
		grid.row(this.ctx.tr("composer.field.line"), new NumberField(true, piece.line()).range(0, 64).onValue(value -> {
			piece.line((int) value);
			this.composition.changed();
		}));
		if (piece.isGlyph()) {
			List<Glyph> variants = this.library.variants(piece.glyph());
			grid.row(this.ctx.tr("composer.field.position"), new Dropdown<>(variants, piece.glyph(), variant -> this.ctx.tr("composer.position", variant.ascent(), variant.font()), variant -> {
				piece.glyph(variant);
				this.composition.changed();
			}));
		}
		TextColor color = piece.style().color();
		grid.row(this.ctx.tr("composer.field.color"), new TextField(color == null ? "" : color.serialize()).placeholder(Text.literal(piece.isGlyph() ? "white" : "")).onChange(value -> {
			piece.style(piece.style().withColor(TextColor.parse(value.trim())));
			this.composition.changed();
		}));
		ClickEvent click = piece.style().clickEvent();
		String action = click == null || click.action() == null ? "none" : click.action().serializedName();
		TextField value = new TextField(click == null || click.value() == null ? "" : click.value());
		grid.row(this.ctx.tr("composer.field.click"), new Dropdown<>(CLICKS, CLICKS.contains(action) ? action : "none", Text::literal, choice -> {
			this.click(piece, choice, value.value());
		}));
		grid.row(this.ctx.tr("composer.field.value"), value.onChange(text -> {
			ClickEvent current = piece.style().clickEvent();
			this.click(piece, current == null ? "none" : current.action().serializedName(), text);
		}));
		HoverEvent hover = piece.style().hoverEvent();
		String hoverText = hover == null || hover.text() == null ? "" : LegacyTextUtil.toLegacy(hover.text());
		grid.row(this.ctx.tr("composer.field.hover"), new TextField(hoverText).placeholder(this.ctx.tr("composer.hover.placeholder")).onChange(text -> {
			piece.style(piece.style().withHoverEvent(text.isEmpty() ? null : HoverEvent.showText(LegacyTextUtil.parse(text))));
			this.composition.changed();
		}));
		if (this.templated) {
			this.templateRows(grid, piece);
		}
		if (piece.isGlyph()) {
			grid.row(null, new Button(this.ctx.tr("composer.stretch"), () -> this.makeStretch(piece))).tooltip(this.ctx.tr("composer.stretch.tooltip"));
		}
		grid.row(null, new Button(this.ctx.tr("composer.front"), () -> this.composition.front(piece)));
		grid.row(null, new Button(this.ctx.tr("composer.back"), () -> this.composition.back(piece))).tooltip(this.ctx.tr("composer.back.tooltip"));
		grid.row(null, new Button(this.ctx.tr("duplicate"), () -> this.composition.duplicate(piece)));
		grid.row(null, new Button(this.ctx.tr("snippets.save"), () -> this.saveSnippet(piece))).tooltip(this.ctx.tr("snippets.save.tooltip"));
		grid.row(null, new Button(this.ctx.tr("delete"), () -> this.composition.remove(piece)));
		grid.size(width, grid.preferredHeight());
	}

	private void templateRows(FormGrid grid, Piece piece) {
		grid.row(this.ctx.tr("composer.field.show_if"), new TextField(piece.showIf()).placeholder(this.ctx.tr("composer.show_if.placeholder")).onChange(value -> {
			piece.showIf(value.strip());
			this.composition.changed();
		})).tooltip(this.ctx.tr("composer.show_if.tooltip"));
		grid.row(null, new Checkbox(this.ctx.tr("composer.extend"), piece.extend(), value -> {
			piece.extend(value);
			this.composition.changed();
		})).tooltip(this.ctx.tr("composer.extend.tooltip"));
		Section section = this.composition.section(piece.line());
		if (section == null) {
			grid.row(null, new Button(this.ctx.tr("composer.section.make"), () -> {
				this.composition.addSection(piece.line(), piece.line());
				this.showProperties();
			})).tooltip(this.ctx.tr("composer.section.tooltip"));
			return;
		}
		grid.row(null, new Label(this.ctx.tr("composer.section.label", section.from(), section.to())).color(Theme.AQUA));
		grid.row(this.ctx.tr("composer.section.from"), new NumberField(true, section.from()).range(0, 64).onValue(value -> {
			section.from((int) value);
			this.composition.changed();
		}));
		grid.row(this.ctx.tr("composer.section.to"), new NumberField(true, section.to()).range(0, 64).onValue(value -> {
			section.to((int) value);
			this.composition.changed();
		}));
		grid.row(this.ctx.tr("composer.section.repeat"), new TextField(section.repeat()).placeholder(Text.literal("items")).onChange(value -> {
			section.repeat(value.strip());
			this.composition.changed();
		})).tooltip(this.ctx.tr("composer.section.repeat.tooltip"));
		grid.row(this.ctx.tr("composer.section.as"), new TextField(section.as()).onChange(value -> {
			section.as(value.strip());
			this.composition.changed();
		}));
		grid.row(this.ctx.tr("composer.field.show_if"), new TextField(section.showIf()).placeholder(this.ctx.tr("composer.show_if.placeholder")).onChange(value -> {
			section.showIf(value.strip());
			this.composition.changed();
		})).tooltip(this.ctx.tr("composer.show_if.tooltip"));
		grid.row(null, new Button(this.ctx.tr("composer.section.remove"), () -> {
			this.composition.removeSection(section);
			this.showProperties();
		}));
	}

	private void click(Piece piece, String action, String value) {
		ClickAction parsed = ClickAction.byName(action);
		piece.style(piece.style().withClickEvent(parsed == null ? null : new ClickEvent(parsed, value)));
		this.composition.changed();
	}

	private List<Text> warnings() {
		List<Text> warnings = new ArrayList<>();
		if (this.composition == null) {
			return warnings;
		}
		Composed composed = this.composition.compose();
		if (this.library.bestSpaces().isEmpty()) {
			warnings.add(this.ctx.tr("composer.warn.spaces"));
		} else if (composed.inexact() > 0) {
			warnings.add(this.ctx.tr("composer.warn.inexact", composed.inexact()));
		}
		if (this.overshoots > 0) {
			warnings.add(this.ctx.tr("composer.warn.height", this.overshoots));
		}
		if (GlyphComposeUtil.overflows(this.composition.pieces(), this.library)) {
			warnings.add(this.ctx.tr("composer.warn.clip"));
		}
		if (composed.width() > SMALLEST_SCREEN) {
			warnings.add(this.ctx.tr("composer.warn.wide"));
		}
		return warnings;
	}

	private List<Text> tooltip() {
		List<Text> lines = new ArrayList<>();
		for (Text warning : this.warnings()) {
			lines.addAll(this.library.metrics().wrap(warning, TOOLTIP_WIDTH));
		}
		return lines;
	}

	private Text status() {
		if (this.composition == null) {
			return Text.literal("");
		}
		Composed composed = this.composition.compose();
		List<Text> parts = new ArrayList<>();
		parts.add(this.ctx.tr("composer.status", composed.width(), composed.lines(), this.canvas.zoomLabel()));
		List<Text> warnings = this.warnings();
		if (!warnings.isEmpty()) {
			parts.add(Text.literal("  "));
			parts.add(this.ctx.tr("composer.warn.count", warnings.size()).withStyle(Style.EMPTY.withColor(Theme.GOLD & 0xFFFFFF)));
		}
		return Text.join(parts);
	}
}
