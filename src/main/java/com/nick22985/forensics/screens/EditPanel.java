package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.Annotation;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.Lookups;
import com.nick22985.forensics.api.Selection;
import com.nick22985.forensics.api.ServerClock;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.TabHost;
import com.nick22985.forensics.api.Teleporter;
import com.nick22985.forensics.api.Undo;
import com.nick22985.forensics.api.util.EditTextUtil;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.api.util.ItemUtil;
import com.nick22985.forensics.api.util.TimeUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.Label;
import com.nick22985.lib.util.ColorUtil;
import com.nick22985.lib.util.ModalUtil;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class EditPanel {
	public static final int WIDTH = 110;
	private static final int BUTTON_GAP = 2;
	private final ModuleContext ctx;
	private final Runnable delete;
	private final Supplier<List<Edit>> marked;
	private final List<Button> buttons = new ArrayList<>();
	private Button trace;
	private Button add;
	private final List<Label> details = new ArrayList<>();
	private TabHost host;
	private Session session;
	private Edit edit;

	public EditPanel(ModuleContext ctx, Runnable delete, Supplier<List<Edit>> marked) {
		this.ctx = ctx;
		this.delete = delete;
		this.marked = marked;
	}

	public void build(TabHost host, Session session, Rect area, boolean vertical) {
		this.host = host;
		this.session = session;
		this.buttons.clear();
		this.details.clear();
		List<Button> made = List.of(
			new Button(this.ctx.tr("edits.teleport"), this::teleport),
			new Button(this.ctx.tr("edits.before"), () -> this.around(true)),
			new Button(this.ctx.tr("edits.after"), () -> this.around(false)),
			new Button(this.ctx.tr("edits.trace"), () -> this.trace(this.targets())),
			new Button(this.ctx.tr("edits.list.add"), this::add),
			new Button(this.ctx.tr("edits.note"), this::note),
			new Button(this.ctx.tr("edits.hide"), this::hide),
			new Button(this.ctx.tr("edits.delete"), this.delete).labelColor(Theme.RED));
		made.get(0).tooltip(this.ctx.tr("edits.teleport.desc"));
		made.get(1).tooltip(this.ctx.tr("edits.before.desc"));
		made.get(2).tooltip(this.ctx.tr("edits.after.desc"));
		made.get(3).tooltip(this.ctx.tr("edits.trace.desc"));
		made.get(4).tooltip(this.ctx.tr("edits.list.add.desc"));
		made.get(5).tooltip(this.ctx.tr("edits.note.desc"));
		made.get(6).tooltip(this.ctx.tr("edits.hide.desc"));
		this.trace = made.get(3);
		this.add = made.get(4);
		if (vertical) {
			int y = area.y();
			for (int i = 0; i < 4; i++) {
				Label label = host.add(new Label(Text.EMPTY).color(i == 0 ? Theme.TEXT : Theme.LABEL));
				if (i == 1) {
					label.tooltip(() -> this.edit == null ? List.of() : ItemUtil.lines(this.edit.item()));
				}
				label.bounds(area.x() + 2, y, area.width() - 4, Theme.ROW);
				this.details.add(label);
				y += Theme.LINE;
			}
			y += Theme.GAP;
			for (Button button : made) {
				host.add(button).bounds(area.x(), y, area.width(), Theme.BUTTON_HEIGHT);
				y += Theme.BUTTON_HEIGHT + BUTTON_GAP;
			}
		} else {
			int x = area.x();
			for (Button button : made) {
				Text widest = button == this.trace ? this.ctx.tr("edits.trace.many", 99) : button == this.add ? this.ctx.tr("edits.list.add.many", 99) : button.label();
				int width = host.host().textWidth(widest) + 12;
				host.add(button).bounds(x, area.y(), width, Theme.BUTTON_HEIGHT);
				x += width + BUTTON_GAP;
			}
		}
		this.buttons.addAll(made);
	}

	public void refresh(Edit edit) {
		this.edit = edit;
		for (Button button : this.buttons) {
			button.enabled(edit != null);
		}
		if (this.trace != null) {
			List<Edit> targets = this.targets();
			this.trace.enabled(!targets.isEmpty());
			this.trace.label(targets.size() > 1 ? this.ctx.tr("edits.trace.many", targets.size()) : this.ctx.tr("edits.trace"));
			this.add.enabled(targets.stream().anyMatch(target -> !this.session.filter().listed(target)));
			this.add.label(targets.size() > 1 ? this.ctx.tr("edits.list.add.many", targets.size()) : this.ctx.tr("edits.list.add"));
		}
		if (this.details.isEmpty()) {
			return;
		}
		if (edit == null) {
			this.details.get(0).text(this.ctx.tr("edits.pick")).color(Theme.FAINT);
			for (int i = 1; i < this.details.size(); i++) {
				this.details.get(i).text(Text.EMPTY);
			}
			return;
		}
		ServerClock clock = this.ctx.services().get(ServerClock.class);
		this.details.get(0).text(Text.literal(edit.player())).color(Theme.TEXT);
		this.details.get(1).text(Text.literal(EditTextUtil.symbol(edit.action()) + " " + EditTextUtil.block(edit))).color(ColorUtil.opaque(EditTextUtil.colour(edit.action())));
		this.details.get(2).text(Text.literal(EditTextUtil.coords(edit.pos()))).color(Theme.AQUA);
		this.details.get(3).text(Text.literal(TimeUtil.shortTime(edit.time(), clock.zone()) + ", " + TimeUtil.ago(edit.time(), Instant.now()))).color(Theme.LABEL);
	}

	private void teleport() {
		if (this.edit == null) {
			return;
		}
		this.ctx.services().get(Selection.class).select(this.session, this.edit);
		this.ctx.services().get(Teleporter.class).teleport(this.edit.pos(), this.edit.world());
		this.host.close();
	}

	private void around(boolean before) {
		if (this.edit == null) {
			return;
		}
		int count = this.ctx.services().get(ForensicsSettings.class).prePostCount();
		String command = this.ctx.services().get(Lookups.class).around(this.edit, before, count, this.ctx.services().get(ServerClock.class).zone());
		if (command == null) {
			this.host.host().toast(this.ctx.tr("lookup.failed"), this.ctx.tr("lookup.unsupported"));
			return;
		}
		this.host.host().toast(this.ctx.tr("lookup.sent"), Text.literal(command));
	}

	public void trace(List<Edit> targets) {
		if (targets.isEmpty()) {
			return;
		}
		Instant oldest = targets.get(0).time();
		for (Edit target : targets) {
			if (target.time().isBefore(oldest)) {
				oldest = target.time();
			}
		}
		Duration slack = TimeUtil.slack(oldest, Instant.now());
		List<String> commands = this.ctx.services().get(Lookups.class).trace(targets, slack);
		if (commands == null) {
			this.host.host().toast(this.ctx.tr("lookup.failed"), this.ctx.tr("lookup.unsupported"));
			return;
		}
		if (commands.isEmpty() && !this.ctx.services().get(ForensicsSettings.class).on()) {
			this.host.host().toast(this.ctx.tr("lookup.off"), this.ctx.tr("lookup.off.desc"));
			return;
		}
		this.session.filter().trace(targets, slack);
		this.ctx.services().get(Selection.class).select(this.session, targets.contains(this.edit) ? this.edit : targets.get(0));
		Text title = targets.size() == 1 ? this.ctx.tr("edits.trace.sent", EditTextUtil.block(targets.get(0))) : this.ctx.tr("edits.trace.sent.many", targets.size());
		this.host.host().toast(title, commands.isEmpty() ? this.ctx.tr("lookup.duplicate.desc") : Text.literal(String.join(", ", commands)));
	}

	private void add() {
		List<Edit> targets = this.targets();
		if (targets.isEmpty()) {
			return;
		}
		int added = this.session.filter().add(targets);
		this.host.host().toast(this.ctx.tr("edits.list.added", added), this.ctx.tr("edits.list.added.desc", this.session.filter().list().size()));
	}

	private List<Edit> targets() {
		List<Edit> marked = this.marked.get();
		List<Edit> targets = new ArrayList<>();
		for (Edit edit : marked.isEmpty() && this.edit != null ? List.of(this.edit) : marked) {
			if (edit.action().item()) {
				targets.add(edit);
			}
		}
		return targets;
	}

	private void note() {
		Edit target = this.edit;
		if (target == null) {
			return;
		}
		Session session = this.session;
		ModalUtil.input(this.host.screen(), this.ctx.tr("edits.note.title", EditTextUtil.coords(target.pos())), "", null, text -> {
			if (text.isBlank()) {
				return;
			}
			Sessions sessions = this.ctx.services().get(Sessions.class);
			sessions.annotate(session.key().server(), new Annotation(target.pos(), session.key().dimension(), Instant.now(), text.trim()));
		});
	}

	private void hide() {
		if (this.edit != null) {
			this.ctx.services().get(Undo.class).hide(this.session, this.edit.player(), ForensicsCommandUtil.message("undo.hide", this.edit.player()));
		}
	}
}
