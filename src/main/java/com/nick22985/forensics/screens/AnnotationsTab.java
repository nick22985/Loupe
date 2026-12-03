package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.Undo;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.api.Annotation;
import com.nick22985.forensics.api.Annotations;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.ServerClock;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.TabHost;
import com.nick22985.forensics.api.Teleporter;
import com.nick22985.forensics.api.util.EditTextUtil;
import com.nick22985.forensics.api.util.TabUtil;
import com.nick22985.forensics.api.util.TimeUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.platform.BlockPos;
import com.nick22985.lib.text.LegacyTextSyntax;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.Row;
import com.nick22985.lib.ui.widget.RowList;
import com.nick22985.lib.ui.widget.TextField;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.ModalUtil;
import com.nick22985.lib.util.WidgetSizeUtil;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class AnnotationsTab implements ForensicsTab {
	private static final int ROW_HEIGHT = 14;
	private final ModuleContext ctx;
	private TabHost screen;
	private Session session;
	private RowList list;
	private Button addHere;
	private Button addCursor;
	private Button clear;
	private String draft = "";

	public AnnotationsTab(ModuleContext ctx) {
		this.ctx = ctx;
	}

	@Override
	public String id() {
		return "notes";
	}

	@Override
	public Text title() {
		return this.ctx.tr("tab.notes");
	}

	@Override
	public String group() {
		return CASE;
	}

	@Override
	public String badge(Session session) {
		return session.annotations().size() == 0 ? null : Integer.toString(session.annotations().size());
	}

	@Override
	public long revision() {
		Session session = this.screen == null ? null : this.screen.session();
		long base = session == null ? 0 : session.annotations().revision();
		return base * 31 + this.ctx.services().get(Selection.class).revision();
	}

	@Override
	public void build(TabHost screen, Rect area) {
		this.screen = screen;
		this.session = screen.session();
		Text hereLabel = this.ctx.tr("notes.add_here");
		Text cursorLabel = this.ctx.tr("notes.add_cursor");
		int hereWidth = WidgetSizeUtil.buttonWidth(screen.host(), hereLabel);
		int cursorWidth = WidgetSizeUtil.buttonWidth(screen.host(), cursorLabel);
		this.addCursor = screen.add(new Button(cursorLabel, () -> this.add(true)));
		this.addCursor.bounds(area.right() - cursorWidth, area.y(), cursorWidth, Theme.BUTTON_HEIGHT);
		this.addHere = screen.add(new Button(hereLabel, () -> this.add(false)));
		this.addHere.bounds(this.addCursor.x() - Theme.GAP - hereWidth, area.y(), hereWidth, Theme.BUTTON_HEIGHT);
		TextField field = screen.add(new TextField(this.draft).placeholder(this.ctx.tr("notes.draft")).onChange(value -> {
			this.draft = value;
			this.buttons();
		}).onSubmit(value -> this.add(false)));
		field.bounds(area.x(), area.y(), this.addHere.x() - Theme.GAP - area.x(), Theme.FIELD_HEIGHT);
		int top = area.y() + Theme.FIELD_HEIGHT + Theme.GAP;
		this.list = screen.add(new RowList());
		this.list.bounds(area.x(), top, area.width(), area.bottom() - top);
		this.clear = screen.footer(this.ctx.tr("notes.clear"), () -> ModalUtil.confirmDanger(screen.screen(), this.ctx.tr("notes.clear.title"),
			this.ctx.tr("notes.clear.message", this.session.annotations().size()), this.ctx.tr("notes.clear"), () -> this.ctx.services().get(Undo.class).clearNotes(this.session, ForensicsCommandUtil.message("undo.notes", this.session.annotations().size()))));
		screen.footerNote(() -> this.ctx.tr("notes.count", this.session.annotations().size()));
		this.refresh();
	}

	@Override
	public void refresh() {
		Annotations annotations = this.session.annotations();
		List<Row> rows = new ArrayList<>();
		for (int i = 0; i < annotations.size(); i++) {
			rows.add(this.row(i, annotations.list().get(i)));
		}
		if (rows.isEmpty()) {
			rows.add(TabUtil.textRow(this.ctx.tr("notes.empty"), Theme.FAINT));
		}
		this.list.rows(rows);
		this.clear.enabled(annotations.size() > 0);
		this.buttons();
	}

	private void buttons() {
		boolean text = !this.draft.isBlank();
		this.addHere.enabled(text);
		this.addCursor.enabled(text && this.ctx.services().get(Selection.class).edit() != null);
	}

	private Row row(int index, Annotation annotation) {
		Row row = new Row(ROW_HEIGHT);
		Annotations annotations = this.session.annotations();
		int right = 2;
		right = TabUtil.rowButton(this.screen.host(), row, new Button(this.ctx.tr("notes.delete"), () -> this.ctx.services().get(Undo.class).removeNote(this.session, index, ForensicsCommandUtil.message("undo.note", EditTextUtil.coords(annotation.pos())))).labelColor(Theme.RED), right);
		right = TabUtil.rowButton(this.screen.host(), row, new Button(this.ctx.tr("notes.edit"), () -> ModalUtil.input(this.screen.screen(), this.ctx.tr("notes.edit.title", index + 1),
			annotation.text(), value -> value.isBlank() ? this.ctx.tr("notes.edit.blank") : null,
			value -> annotations.set(index, new Annotation(annotation.pos(), annotation.world(), annotation.created(), value)))), right);
		int buttonsLeft = TabUtil.rowButton(this.screen.host(), row, new Button(this.ctx.tr("notes.tp"), () -> {
			this.ctx.services().get(Teleporter.class).teleport(annotation.pos(), annotation.world());
			this.screen.close();
		}), right);
		Text text = LegacyTextSyntax.INSTANCE.parse(annotation.text());
		String coords = EditTextUtil.coords(annotation.pos());
		row.decorate((canvas, self) -> {
			int y = self.y() + 3;
			DrawUtil.text(canvas, "#" + (index + 1), self.x() + 4, y, Theme.GOLD);
			DrawUtil.text(canvas, coords, self.x() + 26, y, Theme.AQUA);
			int textX = self.x() + 104;
			DrawUtil.textClipped(canvas, text, textX, y, self.right() - buttonsLeft - textX - Theme.GAP, Theme.TEXT);
		});
		row.tooltip(() -> List.of(text, this.ctx.tr("notes.created", TimeUtil.shortTime(annotation.created(), this.ctx.services().get(ServerClock.class).zone()), annotation.world())));
		return row;
	}

	private void add(boolean cursor) {
		if (this.draft.isBlank()) {
			return;
		}
		Sessions sessions = this.ctx.services().get(Sessions.class);
		BlockPos pos;
		String world;
		if (cursor) {
			Selection selection = this.ctx.services().get(Selection.class);
			Edit edit = selection.edit();
			if (edit == null) {
				return;
			}
			pos = edit.pos();
			world = selection.session().key().dimension();
		} else {
			pos = this.ctx.client().player().position().block();
			world = sessions.dimension();
		}
		sessions.annotate(sessions.server(), new Annotation(pos, world, Instant.now(), this.draft.trim()));
		this.draft = "";
		this.screen.rebuild();
	}
}
