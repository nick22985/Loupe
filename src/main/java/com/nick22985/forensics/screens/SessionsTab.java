package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.Undo;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.api.Edit;
import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.forensics.api.Reports;
import com.nick22985.forensics.api.ServerClock;
import com.nick22985.forensics.api.ServerProfile;
import com.nick22985.forensics.api.ServerProfiles;
import com.nick22985.forensics.api.Session;
import com.nick22985.forensics.api.SessionArchive;
import com.nick22985.forensics.api.SessionData;
import com.nick22985.forensics.api.SessionDiff;
import com.nick22985.forensics.api.SessionFiles;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.Sources;
import com.nick22985.forensics.api.TabHost;
import com.nick22985.forensics.api.Undo;
import com.nick22985.forensics.api.source.LogSource;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.api.util.ShareUtil;
import com.nick22985.forensics.api.util.TabUtil;
import com.nick22985.forensics.api.util.TimeUtil;
import com.nick22985.forensics.screens.util.ScreenUtil;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Rect;
import com.nick22985.lib.ui.Theme;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.Dropdown;
import com.nick22985.lib.ui.widget.Label;
import com.nick22985.lib.ui.widget.Row;
import com.nick22985.lib.ui.widget.RowList;
import com.nick22985.lib.ui.widget.TextField;
import com.nick22985.lib.util.DrawUtil;
import com.nick22985.lib.util.ModalUtil;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class SessionsTab implements ForensicsTab {
	private static final int FORM_WIDTH = 150;
	private static final int ROW_HEIGHT = 14;
	private static final int LABEL_HEIGHT = 10;
	private static final int MAX_WARNINGS = 12;
	private static final int KILOBYTE = 1024;
	private final ModuleContext ctx;
	private TabHost screen;
	private RowList list;
	private Dropdown<String> source;
	private TextField timezone;
	private TextField teleport;
	private long files;

	public SessionsTab(ModuleContext ctx) {
		this.ctx = ctx;
	}

	@Override
	public String id() {
		return "sessions";
	}

	@Override
	public Text title() {
		return this.ctx.tr("tab.sessions");
	}

	@Override
	public String group() {
		return CASE;
	}

	@Override
	public long revision() {
		long hash = this.ctx.services().get(ServerProfiles.class).revision() * 31 + this.ctx.services().get(Sources.class).revision();
		hash = hash * 31 + this.files;
		String server = this.server();
		if (server != null) {
			List<Session> sessions = this.ctx.services().get(Sessions.class).sessionsOf(server);
			hash = hash * 31 + sessions.size();
			for (Session session : sessions) {
				hash = hash * 31 + session.store().revision() * 7 + session.annotations().revision();
			}
		}
		return hash;
	}

	private String server() {
		return this.ctx.services().get(Sessions.class).server();
	}

	@Override
	public void build(TabHost screen, Rect area) {
		this.screen = screen;
		int formX = area.right() - FORM_WIDTH;
		this.list = screen.add(new RowList());
		this.list.bounds(area.x(), area.y(), formX - Theme.GAP * 2 - area.x(), area.height());
		this.form(screen, formX, area.y());
		if (this.ctx.services().find(Reports.class).isPresent()) {
			screen.footer(this.ctx.tr("sessions.report"), this::writeReport);
		}
		screen.footer(this.ctx.tr("sessions.paste"), this::paste);
		screen.footer(this.ctx.tr("sessions.share"), this::share);
		screen.footer(this.ctx.tr("sessions.expire"), this::expire);
		screen.footer(this.ctx.tr("sessions.import"), this::importFile);
		screen.footer(this.ctx.tr("sessions.export"), this::export);
		screen.footer(this.ctx.tr("sessions.save"), this::save);
		this.refresh();
	}

	private void form(TabHost screen, int x, int y) {
		String server = this.server();
		ServerProfile profile = this.ctx.services().get(ServerProfiles.class).get(server);
		Sources sources = this.ctx.services().get(Sources.class);
		List<String> ids = new ArrayList<>();
		ids.add(ServerProfile.AUTO);
		for (LogSource candidate : sources.all()) {
			ids.add(candidate.id());
		}
		String chosen = ids.contains(profile.source()) ? profile.source() : ServerProfile.AUTO;
		this.label(screen, this.ctx.tr("profile.title", server), x, y, Theme.TEXT);
		y += LABEL_HEIGHT + 2;
		this.label(screen, this.ctx.tr("profile.source"), x, y, Theme.LABEL);
		y += LABEL_HEIGHT;
		this.source = screen.add(new Dropdown<>(ids, chosen, id -> {
			LogSource found = sources.find(id);
			return found == null ? this.ctx.tr("profile.auto") : Text.literal(found.displayName());
		}, id -> {
		}));
		this.source.bounds(x, y, FORM_WIDTH, Theme.BUTTON_HEIGHT);
		y += Theme.BUTTON_HEIGHT + Theme.GAP;
		this.label(screen, this.ctx.tr("profile.timezone"), x, y, Theme.LABEL);
		y += LABEL_HEIGHT;
		this.timezone = screen.add(new TextField(profile.timezone().equals(ServerProfile.AUTO) ? "" : profile.timezone()).placeholder(this.ctx.tr("profile.auto"))
			.validator(value -> value.isBlank() || value.trim().equalsIgnoreCase(ServerProfile.AUTO) || TimeUtil.zone(value) != null ? null : this.ctx.tr("profile.bad_zone")));
		this.timezone.bounds(x, y, FORM_WIDTH, Theme.FIELD_HEIGHT);
		y += Theme.FIELD_HEIGHT + Theme.GAP;
		this.label(screen, this.ctx.tr("profile.teleport"), x, y, Theme.LABEL);
		y += LABEL_HEIGHT;
		this.teleport = screen.add(new TextField(profile.teleport().equals(ServerProfile.AUTO) ? "" : profile.teleport()).placeholder(this.ctx.tr("profile.auto")));
		this.teleport.bounds(x, y, FORM_WIDTH, Theme.FIELD_HEIGHT);
		y += Theme.FIELD_HEIGHT + Theme.GAP;
		Button save = screen.add(new Button(this.ctx.tr("profile.save"), this::saveProfile));
		save.bounds(x, y, FORM_WIDTH, Theme.BUTTON_HEIGHT);
		y += Theme.BUTTON_HEIGHT + Theme.GAP;
		screen.add(new Label(() -> {
			LogSource active = sources.active();
			return this.ctx.tr("profile.status", active == null ? this.ctx.tr("profile.none") : Text.literal(active.displayName()),
				ScreenUtil.zone(this.ctx.services().get(ServerClock.class).zone()));
		}).color(Theme.FAINT).wrap(true)).bounds(x, y, FORM_WIDTH, LABEL_HEIGHT * 2);
	}

	private void label(TabHost screen, Text text, int x, int y, int colour) {
		screen.add(new Label(text).color(colour)).bounds(x, y, FORM_WIDTH, LABEL_HEIGHT);
	}

	@Override
	public void refresh() {
		String server = this.server();
		Sessions sessions = this.ctx.services().get(Sessions.class);
		List<Row> rows = new ArrayList<>();
		rows.add(TabUtil.heading(this.ctx.tr("sessions.loaded")));
		List<Session> loaded = sessions.sessionsOf(server);
		for (Session session : loaded) {
			rows.add(this.sessionRow(session, session == sessions.active()));
		}
		if (loaded.isEmpty()) {
			rows.add(TabUtil.textRow(this.ctx.tr("sessions.none_loaded"), Theme.FAINT));
		}
		rows.add(TabUtil.heading(this.ctx.tr("sessions.saved")));
		List<String> names = this.names(server);
		for (String name : names) {
			rows.add(this.fileRow(server, name));
		}
		if (names.isEmpty()) {
			rows.add(TabUtil.textRow(this.ctx.tr("sessions.no_files"), Theme.FAINT));
		}
		this.list.rows(rows);
	}

	private List<String> names(String server) {
		try {
			return this.ctx.services().get(SessionFiles.class).list(server, "");
		} catch (IOException e) {
			return List.of();
		}
	}

	private Row sessionRow(Session session, boolean active) {
		Row row = new Row(ROW_HEIGHT);
		int buttonsLeft = TabUtil.rowButton(this.screen.host(), row, new Button(this.ctx.tr("sessions.clear"), () -> ModalUtil.confirmDanger(this.screen.screen(),
			this.ctx.tr("sessions.clear.title"), this.ctx.tr("sessions.clear.message", session.store().size(), ScreenUtil.dimension(session.key().dimension())), this.ctx.tr("sessions.clear"), () -> {
				this.ctx.services().get(Undo.class).clear(session, ForensicsCommandUtil.message("undo.clear", session.store().size()));
			})).labelColor(Theme.RED), 2);
		Text counts = this.ctx.tr("sessions.counts", session.store().size(), session.annotations().size());
		row.decorate((canvas, self) -> {
			int y = self.y() + 3;
			int x = self.x() + 4;
			x += DrawUtil.textClipped(canvas, ScreenUtil.dimension(session.key().dimension()), x, y, 100, active ? Theme.GREEN : Theme.TEXT) + Theme.GAP * 2;
			DrawUtil.textClipped(canvas, counts, x, y, self.right() - buttonsLeft - x - Theme.GAP, Theme.LABEL);
		});
		if (active) {
			row.tooltip(() -> List.of(this.ctx.tr("sessions.current")));
		}
		return row;
	}

	private Row fileRow(String server, String name) {
		Row row = new Row(ROW_HEIGHT);
		int right = 2;
		right = TabUtil.rowButton(this.screen.host(), row, new Button(this.ctx.tr("sessions.delete"), () -> ModalUtil.confirmDanger(this.screen.screen(),
			this.ctx.tr("sessions.delete.title"), this.ctx.tr("sessions.delete.message", name), this.ctx.tr("sessions.delete"), () -> this.attempt(() -> {
				this.ctx.services().get(SessionFiles.class).delete(server, name);
				this.files++;
			}))).labelColor(Theme.RED), right);
		right = TabUtil.rowButton(this.screen.host(), row, new Button(this.ctx.tr("sessions.replace"), () -> this.load(server, name, true)), right);
		right = TabUtil.rowButton(this.screen.host(), row, new Button(this.ctx.tr("sessions.compare"), () -> this.compare(server, name)), right);
		int buttonsLeft = TabUtil.rowButton(this.screen.host(), row, new Button(this.ctx.tr("sessions.load"), () -> this.load(server, name, false)), right);
		row.decorate((canvas, self) -> DrawUtil.textClipped(canvas, name, self.x() + 4, self.y() + 3, self.right() - buttonsLeft - self.x() - 4 - Theme.GAP, Theme.TEXT));
		row.tooltip(() -> List.of(Text.literal(name), this.ctx.tr("sessions.file_hint")));
		return row;
	}

	private void load(String server, String name, boolean replace) {
		this.attempt(() -> this.report(this.ctx.services().get(SessionArchive.class).load(server, name, replace)));
	}

	private void saveProfile() {
		if (!this.timezone.valid()) {
			return;
		}
		String server = this.server();
		ServerProfiles profiles = this.ctx.services().get(ServerProfiles.class);
		ServerProfile profile = profiles.get(server).withSource(this.source.value()).withTimezone(this.orAuto(this.timezone.value()))
			.withTeleport(this.orAuto(this.teleport.value()));
		this.attempt(() -> {
			profiles.save(server, profile);
			this.screen.host().toast(this.ctx.tr("profile.saved"), Text.literal(server));
		});
	}

	private String orAuto(String value) {
		return value.isBlank() ? ServerProfile.AUTO : value.trim();
	}

	private void save() {
		String server = this.server();
		SessionArchive archive = this.ctx.services().get(SessionArchive.class);
		ModalUtil.input(this.screen.screen(), this.ctx.tr("sessions.save.title"), archive.defaultName(server), this::nameError, name -> this.attempt(() -> {
			int edits = archive.save(server, name.trim());
			this.files++;
			this.screen.host().toast(this.ctx.tr("sessions.saved_toast", edits), Text.literal(name.trim()));
		}));
	}

	private void export() {
		String server = this.server();
		SessionArchive archive = this.ctx.services().get(SessionArchive.class);
		ModalUtil.input(this.screen.screen(), this.ctx.tr("sessions.export.title"), archive.defaultName(server), this::nameError, name -> this.attempt(() -> {
			Path path = archive.export(server, name.trim());
			this.screen.host().toast(this.ctx.tr("sessions.exported"), Text.literal(path.getFileName().toString()));
			this.ctx.client().system().openFile(path.getParent());
		}));
	}

	private void writeReport() {
		Reports reports = this.ctx.services().get(Reports.class);
		ModalUtil.input(this.screen.screen(), this.ctx.tr("sessions.report.title"), this.ctx.services().get(SessionArchive.class).defaultName(this.server()), this::nameError, name -> this.attempt(() -> {
			Path folder = reports.create(name.trim(), false);
			if (folder == null) {
				ModalUtil.notice(this.screen.screen(), this.ctx.tr("sessions.report"), this.ctx.tr("sessions.report.empty"));
				return;
			}
			this.screen.host().toast(this.ctx.tr("sessions.reported"), Text.literal(folder.getFileName().toString()));
			this.ctx.client().system().openFile(folder);
		}));
	}

	private void importFile() {
		ModalUtil.input(this.screen.screen(), this.ctx.tr("sessions.import.title"), "", value -> {
			Path path = ScreenUtil.path(value);
			return path != null && Files.isRegularFile(path) ? null : this.ctx.tr("sessions.import.missing");
		}, value -> this.importPath(ScreenUtil.path(value)));
	}

	private void share() {
		String server = this.server();
		SessionArchive archive = this.ctx.services().get(SessionArchive.class);
		if (archive.edits(server) == 0) {
			ModalUtil.notice(this.screen.screen(), this.ctx.tr("sessions.share"), this.ctx.tr("sessions.share.empty"));
			return;
		}
		this.attempt(() -> {
			String code = archive.shareCode(server);
			this.ctx.client().system().setClipboard(code);
			this.screen.host().toast(this.ctx.tr("sessions.shared"), this.ctx.tr("sessions.shared.size", archive.edits(server), Math.max(1, code.length() / KILOBYTE)));
		});
	}

	private void paste() {
		String code = this.ctx.client().system().clipboard();
		if (!ShareUtil.looksLikeCode(code)) {
			ModalUtil.notice(this.screen.screen(), this.ctx.tr("sessions.paste"), this.ctx.tr("sessions.paste.none"));
			return;
		}
		this.attempt(() -> this.report(this.ctx.services().get(SessionArchive.class).importCode(this.server(), code, false)));
	}

	private void compare(String server, String name) {
		SessionArchive archive = this.ctx.services().get(SessionArchive.class);
		this.attempt(() -> {
			SessionDiff diff = archive.diff(server, name, null);
			StringBuilder players = new StringBuilder();
			for (Map.Entry<String, Integer> entry : diff.newerByPlayer().entrySet()) {
				players.append('\n').append(entry.getKey()).append("  +").append(entry.getValue());
			}
			Text message = Text.join(List.of(this.ctx.tr("sessions.compare.counts", diff.onlyNewer().size(), diff.onlyOlder().size(), diff.shared()), Text.literal(players.toString())));
			if (diff.onlyNewer().isEmpty()) {
				ModalUtil.notice(this.screen.screen(), this.ctx.tr("sessions.compare.title", name), message);
				return;
			}
			ModalUtil.confirm(this.screen.screen(), this.ctx.tr("sessions.compare.title", name), Text.join(List.of(message, Text.literal("\n\n"), this.ctx.tr("sessions.compare.isolate"))), () -> {
				List<Edit> before = archive.current(server);
				archive.isolate(server, diff.onlyNewer());
				this.ctx.services().get(Undo.class).push(ForensicsCommandUtil.message("undo.isolate", name), () -> archive.isolate(server, before));
			});
		});
	}

	private void importPath(Path path) {
		this.attempt(() -> this.report(this.ctx.services().get(SessionArchive.class).importLegacy(this.server(), path)));
	}

	private void expire() {
		ModalUtil.input(this.screen.screen(), this.ctx.tr("sessions.expire.title"), "30d", value -> TimeUtil.duration(value) == null ? this.ctx.tr("sessions.expire.bad") : null,
			value -> this.attempt(() -> {
				Duration age = TimeUtil.duration(value);
				int deleted = this.ctx.services().get(SessionFiles.class).expire(this.server(), Instant.now().minus(age));
				this.files++;
				this.screen.host().toast(this.ctx.tr("sessions.expired", deleted), Text.literal(value.trim()));
			}));
	}

	private Text nameError(String name) {
		return this.ctx.services().get(SessionFiles.class).validName(name.trim()) ? null : this.ctx.tr("sessions.bad_name");
	}

	private void report(SessionData data) {
		this.files++;
		this.screen.host().toast(this.ctx.tr("sessions.loaded_toast"), this.ctx.tr("sessions.counts", data.edits().size(), data.annotations().size()));
		if (!data.warnings().isEmpty()) {
			List<String> warnings = data.warnings().subList(0, Math.min(MAX_WARNINGS, data.warnings().size()));
			ModalUtil.notice(this.screen.screen(), this.ctx.tr("sessions.warnings", data.warnings().size()), Text.literal(String.join("\n", warnings)));
		}
	}

	private void attempt(FileAction action) {
		try {
			action.run();
		} catch (IOException e) {
			ModalUtil.error(this.screen.screen(), this.ctx.tr("sessions.failed"), Text.literal(String.valueOf(e.getMessage())));
		}
	}

	@Override
	public boolean dropped(List<Path> paths) {
		boolean any = false;
		for (Path path : paths) {
			if (Files.isRegularFile(path)) {
				this.importPath(path);
				any = true;
			}
		}
		return any;
	}
}
