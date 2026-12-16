package com.nick22985.forensics.triggers;

import com.nick22985.forensics.api.Display;
import com.nick22985.forensics.api.ForensicsSettings;
import com.nick22985.forensics.api.ServerProfile;
import com.nick22985.forensics.api.ServerProfiles;
import com.nick22985.forensics.api.Sessions;
import com.nick22985.forensics.api.util.ForensicsCommandUtil;
import com.nick22985.forensics.triggers.util.TriggerUtil;
import com.nick22985.lib.hook.ChatKind;
import com.nick22985.lib.hook.ChatReceiveEvent;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.module.ModuleContext;
import com.nick22985.lib.text.Formatting;
import com.nick22985.lib.text.Style;
import com.nick22985.lib.text.Text;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TriggerEngine {
	public static final int PRIORITY = -50;
	private static final long COMMAND_GAP = 1000;
	private static final String NOTIFY_SOUND = "minecraft:block.note_block.pling";
	private final ModuleContext ctx;
	private final TriggerSettings settings;
	private final Map<String, Long> fired = new HashMap<>();
	private long lastCommand;
	private boolean running;

	public TriggerEngine(ModuleContext ctx, TriggerSettings settings) {
		this.ctx = ctx;
		this.settings = settings;
	}

	public void register() {
		this.ctx.hooks().on(CoreHooks.CHAT_RECEIVE, PRIORITY, this::receive);
	}

	public TriggerSettings settings() {
		return this.settings;
	}

	public long revision() {
		return this.settings.revision() * 31 + this.ctx.services().get(ServerProfiles.class).revision();
	}

	public String server() {
		return this.ctx.services().get(Sessions.class).server();
	}

	public Boolean override(String server, String name) {
		if (server == null) {
			return null;
		}
		ServerProfile profile = this.ctx.services().get(ServerProfiles.class).get(server);
		return TriggerUtil.overrides(profile.triggers()).get(name.toLowerCase(Locale.ROOT));
	}

	public void override(String server, String name, Boolean state) throws IOException {
		ServerProfiles profiles = this.ctx.services().get(ServerProfiles.class);
		ServerProfile profile = profiles.get(server);
		profiles.save(server, profile.withTriggers(TriggerUtil.override(profile.triggers(), name, state)));
		this.settings.touch();
	}

	public boolean active(TriggerRule rule, String server) {
		Boolean override = this.override(server, rule.name());
		return override != null ? override : rule.enabled();
	}

	public List<TriggerMatch> matches(String line) {
		List<TriggerMatch> out = new ArrayList<>();
		for (TriggerRule rule : this.settings.rules()) {
			Matcher matcher = rule.pattern().matcher(line);
			if (matcher.find()) {
				out.add(new TriggerMatch(rule, TriggerUtil.fill(rule.action().argument(), matcher)));
			}
		}
		return out;
	}

	public List<TriggerMatch> check(String server, ChatKind kind, String line, long now) {
		List<TriggerMatch> out = new ArrayList<>();
		if (this.running) {
			return out;
		}
		for (TriggerRule rule : this.settings.rules()) {
			if (!rule.scope().accepts(kind) || !rule.appliesTo(server) || !this.active(rule, server)) {
				continue;
			}
			Matcher matcher = rule.pattern().matcher(line);
			if (!matcher.find()) {
				continue;
			}
			String key = rule.name().toLowerCase(Locale.ROOT);
			Long last = this.fired.get(key);
			if (last != null && now - last < rule.cooldown() * 1000L) {
				continue;
			}
			TriggerMatch match = new TriggerMatch(rule, TriggerUtil.fill(rule.action().argument(), matcher));
			if (this.run(match, line, now)) {
				this.fired.put(key, now);
				out.add(match);
			}
		}
		return out;
	}

	private void receive(ChatReceiveEvent event) {
		String server = this.server();
		if (server == null || this.running || !this.ctx.services().get(ForensicsSettings.class).on()) {
			return;
		}
		String line = this.ctx.client().chat().resolve(event.original()).plain();
		this.check(server, event.kind(), line, System.currentTimeMillis());
	}

	private boolean run(TriggerMatch match, String line, long now) {
		this.running = true;
		try {
			switch (match.rule().action().kind()) {
				case COMMAND -> {
					if (now - this.lastCommand < COMMAND_GAP) {
						return false;
					}
					this.lastCommand = now;
					this.ctx.client().commands().send(TriggerUtil.command(match.argument()));
				}
				case DISPLAY -> {
					Display display = this.ctx.services().find(Display.class).orElse(null);
					if (display == null) {
						return false;
					}
					boolean shown = switch (match.argument()) {
						case "on" -> true;
						case "off" -> false;
						default -> !display.shown();
					};
					display.shown(shown);
				}
				case NOTIFY -> {
					String shown = match.argument().isEmpty() ? line : match.argument();
					this.ctx.client().chat().message(Text.join(List.of(
						ForensicsCommandUtil.info(this.ctx.tr("trigger.notify", match.rule().name())),
						Text.literal(shown, Style.EMPTY.withColor(Formatting.YELLOW)))));
					this.ctx.client().sounds().play(NOTIFY_SOUND, 1F, 1.5F);
				}
			}
			return true;
		} finally {
			this.running = false;
		}
	}
}
