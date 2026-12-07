package com.nick22985.designer.screen;

import com.nick22985.designer.DesignStore;
import com.nick22985.designer.export.PaperExport;
import com.nick22985.designer.model.Design;
import com.nick22985.designer.model.Edition;
import com.nick22985.designer.model.Part;
import com.nick22985.designer.model.PartGroup;
import com.nick22985.designer.model.PartKind;
import com.nick22985.designer.glyph.GlyphLibrary;
import com.nick22985.designer.template.Rendered;
import com.nick22985.designer.template.TemplateRenderUtil;
import com.nick22985.designer.template.TemplateUtil;
import com.nick22985.designer.util.ExportUtil;
import com.nick22985.designer.util.PaperCodeUtil;
import com.nick22985.designer.util.PartFieldUtil;
import com.nick22985.designer.util.PartJsonUtil;
import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.CapturedDialog;
import com.nick22985.lib.platform.DialogPreviewEvent;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Canvas;
import com.nick22985.lib.ui.PanelScreen;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.text.RichTextAction;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.LineList;
import com.nick22985.lib.ui.widget.MenuOption;
import com.nick22985.lib.ui.widget.RichTextField;
import com.nick22985.lib.ui.widget.RichToolbar;
import com.nick22985.lib.ui.widget.ScrollPanel;
import com.nick22985.lib.ui.widget.Segmented;
import com.nick22985.lib.ui.widget.TextField;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.JsonUtil;
import com.nick22985.lib.util.ModalUtil;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class DesignerScreen extends PanelScreen {
	private static final int LINE = 12;
	private static final int NAME_WIDTH = 140;
	private static final int MIN_LEFT = 190;
	private static final int MAX_LEFT = 270;
	private static final int SAVE_TICKS = 40;
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

	private final ModuleContext ctx;
	private final DesignStore store;
	private Part selected;
	private LineList list;
	private PartForm form;
	private PreviewPane preview;
	private List<Part> rows = List.of();
	private boolean dirty;
	private int ticks;
	private Rendered rendered;
	private GlyphLibrary library;

	public DesignerScreen(ModuleContext ctx, DesignStore store) {
		super(ctx.tr("title"));
		this.ctx = ctx;
		this.store = store;
	}

	public Design design() {
		return this.store.current();
	}

	public Part selected() {
		return this.selected;
	}

	public PreviewPane preview() {
		return this.preview;
	}

	public Rendered rendered() {
		if (this.rendered == null) {
			Design design = this.design();
			try {
				this.rendered = TemplateRenderUtil.render(design, design.templated() ? this.library() : null);
			} catch (RuntimeException e) {
				this.ctx.log().warn("Could not fill the design template: " + e.getMessage());
				this.rendered = new Rendered(design, new IdentityHashMap<>());
			}
		}
		return this.rendered;
	}

	private Design output() {
		return this.rendered().design();
	}

	private GlyphLibrary library() {
		if (this.library == null) {
			this.library = GlyphLibrary.load(this.ctx.client().resources(), this.host());
		}
		return this.library;
	}

	@Override
	protected Text subtitle() {
		return this.ctx.tr(this.design().edition() == Edition.JAVA ? "subtitle.java" : "subtitle.bedrock");
	}

	@Override
	protected void buildPanel() {
		Design design = this.design();
		Segmented edition = new Segmented(List.of(this.ctx.tr("edition.java"), this.ctx.tr("edition.bedrock")), design.edition().ordinal(), index -> {
			this.design().edition(Edition.values()[index]);
			this.selected = null;
			this.changed();
			this.rebuild();
		});
		int editionWidth = edition.preferredWidth(this.host());
		this.add(edition).bounds(this.bodyX, this.bodyY, editionWidth, Theme.BUTTON_HEIGHT);
		int left = DrawUtil.clamp(this.bodyWidth * 2 / 5, MIN_LEFT, MAX_LEFT);
		TextField name = new TextField(design.name()).placeholder(this.ctx.tr("name.placeholder")).onChange(value -> {
			this.design().name(value);
			this.changed();
		});
		int nameX = this.bodyX + editionWidth + Theme.GAP;
		this.add(name).bounds(nameX, this.bodyY, Math.max(NAME_WIDTH, this.bodyX + left - nameX), Theme.FIELD_HEIGHT);
		int top = this.bodyY + Theme.FIELD_HEIGHT + Theme.GAP;
		int bottom = this.bodyY + this.bodyHeight;
		int listHeight = Math.max(LINE * 4, (bottom - top) * 2 / 7);
		this.list = this.add(new LineList(LINE));
		this.list.bounds(this.bodyX, top, left, listHeight);
		this.list.painter(this::paintRow).onSelect(index -> this.select(this.rows.get(index)));
		int actionsY = top + listHeight + Theme.GAP;
		int actionX = this.bodyX;
		actionX = this.action(actionX, actionsY, this.ctx.tr("add"), this::openAdd);
		actionX = this.action(actionX, actionsY, this.ctx.tr("duplicate"), button -> this.duplicate());
		actionX = this.action(actionX, actionsY, Text.literal("↑"), button -> this.move(-1));
		actionX = this.action(actionX, actionsY, Text.literal("↓"), button -> this.move(1));
		this.action(actionX, actionsY, this.ctx.tr("delete"), button -> this.delete());
		int toolbarY = actionsY + Theme.BUTTON_HEIGHT + Theme.GAP;
		List<RichTextAction> actions = this.ctx.registry(RichTextAction.REGISTRY).values();
		RichToolbar toolbar = this.add(new RichToolbar(new RichTextField(false), actions));
		toolbar.bounds(this.bodyX, toolbarY, left, Theme.BUTTON_HEIGHT);
		int formY = toolbarY + Theme.BUTTON_HEIGHT + Theme.GAP;
		ScrollPanel fields = this.add(new ScrollPanel());
		fields.bounds(this.bodyX, formY, left, bottom - formY);
		this.form = new PartForm(this.ctx, fields, toolbar, this::changed, this::compose, () -> this.design().templated());
		int previewX = this.bodyX + left + Theme.GAP;
		this.preview = this.add(new PreviewPane(this.ctx, this::rendered, this::selected, this::select));
		this.preview.bounds(previewX, top, this.bodyX + this.bodyWidth - previewX, bottom - top);
		this.doneButton();
		Button test = this.footerButton(this.ctx.tr("test"), this::test);
		boolean supported = this.ctx.client().dialogs().supported();
		test.enabled(supported && design.edition() == Edition.JAVA);
		test.tooltip(this.ctx.tr(supported ? "test.tooltip" : "test.unsupported"));
		Button copy = this.footerButton(this.ctx.tr("copy"), null);
		copy.onPress(this::openCopy);
		Button file = this.footerButton(this.ctx.tr("file"), null);
		file.onPress(this::openFile);
		if (this.selected == null || !this.allParts().contains(this.selected)) {
			this.selected = design.root();
		}
		this.refreshList();
		this.form.show(this.selected);
	}

	private int action(int x, int y, Text label, Consumer<Button> onPress) {
		Button button = new Button(label, onPress);
		int width = Math.max(18, this.host().textWidth(label) + 10);
		this.add(button).bounds(x, y, width, Theme.BUTTON_HEIGHT);
		return x + width + 2;
	}

	private List<Part> allParts() {
		Design design = this.design();
		List<Part> parts = new ArrayList<>();
		parts.add(design.data());
		parts.add(design.root());
		parts.addAll(design.parts());
		if (design.usesExit()) {
			parts.add(design.exit());
		}
		return parts;
	}

	private void refreshList() {
		this.rows = this.allParts();
		this.list.count(this.rows.size());
		this.list.selected(this.rows.indexOf(this.selected));
	}

	private void paintRow(Canvas canvas, int index, int x, int y, int width, boolean hovered) {
		Part part = this.rows.get(index);
		if (part.kind() == PartKind.DATA) {
			int used = DrawUtil.textClipped(canvas, this.ctx.tr("kind.data"), x, y + 2, width, Theme.AQUA);
			DrawUtil.textClipped(canvas, this.dataSummary(part), x + used + 6, y + 2, Math.max(0, width - used - 6), Theme.FAINT);
			return;
		}
		int indent = part.kind().group() == PartGroup.ROOT ? 0 : 8;
		Text name = this.ctx.tr("kind." + part.kind().key());
		if (part.kind().group() == PartGroup.ROOT) {
			name = Text.join(List.of(name, Text.literal(" (" + part.string("type") + ")")));
		}
		int used = DrawUtil.textClipped(canvas, name, x + indent, y + 2, width - indent, part.kind().group() == PartGroup.ROOT ? Theme.GOLD : Theme.TEXT);
		Text summary = this.summary(part);
		int summaryX = x + indent + used + 6;
		if (!summary.isEmpty() && summaryX < x + width) {
			DrawUtil.textClipped(canvas, Text.literal(PartFieldUtil.readable(summary.plain())), summaryX, y + 2, x + width - summaryX, Theme.FAINT);
		}
	}

	private Text dataSummary(Part part) {
		if (!part.bool("enabled")) {
			return this.ctx.tr("template.off");
		}
		try {
			return this.ctx.tr("template.on", TemplateUtil.data(part.string("json")).size());
		} catch (JsonException e) {
			return this.ctx.tr("template.invalid");
		}
	}

	private Text summary(Part part) {
		for (String key : List.of("label", "contents", "text", "title", "item")) {
			if (part.kind().field(key) == null) {
				continue;
			}
			Object value = part.get(key);
			if (value instanceof Text) {
				return (Text) value;
			}
			return Text.literal(part.string(key).replaceAll("§.", ""));
		}
		return Text.EMPTY;
	}

	public void select(Part part) {
		this.selected = part;
		this.list.selected(this.rows.indexOf(part));
		if (this.list.selected() >= 0) {
			this.list.ensureVisible(this.list.contentY() + this.list.selected() * LINE, this.list.contentY() + (this.list.selected() + 1) * LINE);
		}
		this.form.show(part);
	}

	private void changed() {
		this.dirty = true;
		this.rendered = null;
		if (this.list != null) {
			this.refreshList();
		}
	}

	private void openAdd(Button anchor) {
		List<MenuOption> options = new ArrayList<>();
		for (PartKind kind : PartFieldUtil.addable(this.design().root())) {
			options.add(MenuOption.of(this.ctx.tr("kind." + kind.key()), () -> this.insert(new Part(kind))));
		}
		if (options.isEmpty()) {
			options.add(MenuOption.of(this.ctx.tr("add.none"), null).enabled(false));
		}
		ModalUtil.popover(anchor, options);
	}

	private void insert(Part part) {
		this.design().add(part);
		this.changed();
		this.select(part);
	}

	private void duplicate() {
		if (this.selected == null || !this.design().parts().contains(this.selected)) {
			return;
		}
		Part copy = this.selected.copy();
		List<Part> parts = this.design().parts();
		parts.add(parts.indexOf(this.selected) + 1, copy);
		this.changed();
		this.select(copy);
	}

	private void move(int direction) {
		List<Part> parts = this.design().parts();
		int index = parts.indexOf(this.selected);
		if (index < 0) {
			return;
		}
		this.design().move(index, direction);
		this.changed();
		this.select(this.selected);
	}

	private void delete() {
		List<Part> parts = this.design().parts();
		int index = parts.indexOf(this.selected);
		if (index < 0) {
			return;
		}
		parts.remove(index);
		this.changed();
		this.select(parts.isEmpty() ? this.design().root() : parts.get(Math.min(index, parts.size() - 1)));
	}

	private void openFile(Button anchor) {
		List<MenuOption> options = new ArrayList<>();
		options.add(MenuOption.of(this.ctx.tr("save"), this::save));
		options.add(MenuOption.of(this.ctx.tr("open"), this::openSaved));
		options.add(MenuOption.of(this.ctx.tr("import"), this::importClipboard));
		options.add(MenuOption.of(this.ctx.tr("captured"), this::openCaptured));
		options.add(MenuOption.separator());
		options.add(MenuOption.of(this.ctx.tr("new"), () -> ModalUtil.confirm(this, this.ctx.tr("new.title"), this.ctx.tr("new.message"), () -> this.replace(Design.of()))));
		ModalUtil.popover(anchor, options);
	}

	private void openCopy(Button anchor) {
		Design raw = this.design();
		Design design = this.output();
		List<MenuOption> options = new ArrayList<>();
		if (design.edition() == Edition.JAVA) {
			options.add(MenuOption.of(this.ctx.tr("copy.json"), () -> this.copy(ExportUtil.dialogJson(design))));
			options.add(MenuOption.of(this.ctx.tr("copy.command"), () -> this.copy(ExportUtil.dialogCommand(design))));
			options.add(MenuOption.of(this.ctx.tr("copy.datapack"), this::exportDatapack));
			options.add(MenuOption.of(this.ctx.tr("copy.paper"), this::exportPaper));
		} else {
			options.add(MenuOption.of(this.ctx.tr("copy.form"), () -> this.copy(ExportUtil.formJson(design))));
			options.add(MenuOption.of(this.ctx.tr("copy.cumulus"), () -> this.copy(ExportUtil.cumulus(design))));
		}
		options.add(MenuOption.separator());
		options.add(MenuOption.of(this.ctx.tr("copy.design"), () -> this.copy(JsonUtil.pretty(PartJsonUtil.encode(raw)))));
		ModalUtil.popover(anchor, options);
	}

	private void copy(String value) {
		this.ctx.client().system().setClipboard(value);
		this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr("copied"));
	}

	private void exportDatapack() {
		try {
			Path file = this.store.exportDatapack(this.output());
			this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr("exported", ExportUtil.namespace(this.design().name()) + ":" + ExportUtil.path(this.design().name())));
			this.ctx.client().system().openFile(file.getParent());
		} catch (IOException e) {
			ModalUtil.error(this, this.ctx.tr("error.title"), Text.literal(String.valueOf(e.getMessage())));
		}
	}

	private void exportPaper() {
		Design design = this.design();
		PaperExport export = PaperCodeUtil.export(design, design.templated() ? this.library() : null);
		try {
			Path folder = this.store.exportPaper(design, export);
			this.ctx.client().system().setClipboard(export.main().content());
			String key = export.warnings().isEmpty() ? "paper.exported" : "paper.warnings";
			this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr(key, export.files().size(), export.warnings().size()));
			this.ctx.client().system().openFile(folder);
		} catch (IOException e) {
			ModalUtil.error(this, this.ctx.tr("error.title"), Text.literal(String.valueOf(e.getMessage())));
		}
	}

	private void test() {
		String json = ExportUtil.dialogJson(this.output());
		this.saveQuietly();
		String error = this.ctx.client().dialogs().open(json, this::tested);
		if (error != null) {
			ModalUtil.error(this, this.ctx.tr("test.failed"), Text.literal(error));
		}
	}

	private void tested(DialogPreviewEvent event) {
		String key = "test." + event.action().name().toLowerCase(Locale.ROOT);
		this.ctx.client().screens().toast(this.ctx.tr("test.title"), this.ctx.tr(key, event.value(), event.detail() == null ? "" : event.detail()));
	}

	private void importClipboard() {
		String clipboard = this.ctx.client().system().clipboard();
		try {
			this.replace(ExportUtil.read(clipboard == null ? "" : clipboard, this.design()));
		} catch (JsonException e) {
			ModalUtil.error(this, this.ctx.tr("import.failed"), Text.literal(e.getMessage()));
		}
	}

	public void compose(Part part, String key) {
		this.ctx.client().screens().open(new GlyphComposerScreen(this.ctx, part, key, this.design().templated(), this::changed));
	}

	private void openCaptured() {
		List<CapturedDialog> dialogs = this.ctx.client().dialogs().captured();
		if (dialogs.isEmpty()) {
			ModalUtil.notice(this, this.ctx.tr("captured.title"), this.ctx.tr(this.ctx.client().dialogs().supported() ? "captured.empty" : "test.unsupported"));
			return;
		}
		ModalUtil.pick(this, this.ctx.tr("captured.title"), dialogs, dialog -> Text.literal(PartFieldUtil.readable(dialog.title()).isEmpty() ? "-" : PartFieldUtil.readable(dialog.title())), dialog -> TIME.format(Instant.ofEpochMilli(dialog.time())), this::importCaptured);
	}

	private void importCaptured(CapturedDialog dialog) {
		try {
			Design design = ExportUtil.read(dialog.json(), this.design());
			design.name(ExportUtil.id(dialog.title()));
			this.replace(design);
		} catch (JsonException e) {
			ModalUtil.error(this, this.ctx.tr("captured.failed"), Text.literal(e.getMessage()));
		}
	}

	private void openSaved() {
		List<String> names = this.store.list();
		if (names.isEmpty()) {
			ModalUtil.notice(this, this.ctx.tr("open.title"), this.ctx.tr("open.empty"));
			return;
		}
		ModalUtil.pick(this, this.ctx.tr("open.title"), names, Text::literal, name -> "", name -> {
			try {
				this.replace(this.store.load(name));
			} catch (IOException | JsonException e) {
				ModalUtil.error(this, this.ctx.tr("error.title"), Text.literal(String.valueOf(e.getMessage())));
			}
		});
	}

	private void save() {
		try {
			String file = this.store.save(this.design());
			this.ctx.client().screens().toast(this.ctx.tr("title"), this.ctx.tr("saved", file));
		} catch (IOException e) {
			ModalUtil.error(this, this.ctx.tr("error.title"), Text.literal(String.valueOf(e.getMessage())));
		}
	}

	public void replace(Design design) {
		this.store.current(design);
		this.selected = null;
		this.rendered = null;
		this.dirty = true;
		this.preview.resetScroll();
		this.rebuild();
	}

	@Override
	protected void onTick() {
		this.ticks++;
		if (this.dirty && this.ticks % SAVE_TICKS == 0) {
			this.saveQuietly();
		}
	}

	@Override
	public void onRemoved() {
		this.saveQuietly();
	}

	private void saveQuietly() {
		this.dirty = false;
		try {
			this.store.saveCurrent();
		} catch (IOException e) {
			this.ctx.log().warn("Could not save the current design: " + e.getMessage());
		}
	}
}
