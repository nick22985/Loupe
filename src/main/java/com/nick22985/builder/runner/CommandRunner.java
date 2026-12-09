package com.nick22985.builder.runner;

import com.nick22985.lib.hook.ClientTickEvent;
import com.nick22985.lib.hook.CoreHooks;
import com.nick22985.lib.module.ModuleContext;
import java.util.List;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public final class CommandRunner {
	private final ModuleContext ctx;
	private final RunnerSettings settings;
	private String script;
	private List<ScriptLine> commands = List.of();
	private int next;
	private int delay;
	private int wait;
	private boolean running;
	private long version;

	public CommandRunner(ModuleContext ctx, RunnerSettings settings) {
		this.ctx = ctx;
		this.settings = settings;
	}

	public void register() {
		this.ctx.hooks().on(CoreHooks.CLIENT_TICK, this::tick);
		this.ctx.hooks().on(CoreHooks.WORLD_LEAVE, event -> this.halt());
	}

	public void start(String script, List<ScriptLine> commands, int delay) {
		if (commands.isEmpty()) {
			return;
		}
		this.script = script;
		this.commands = List.copyOf(commands);
		this.next = 0;
		this.delay = Math.max(1, delay);
		this.wait = 0;
		this.running = true;
		this.version++;
	}

	public boolean stop() {
		if (!this.running) {
			return false;
		}
		this.finish(false);
		return true;
	}

	public boolean running() {
		return this.running;
	}

	public String script() {
		return this.running ? this.script : null;
	}

	public int sent() {
		return this.next;
	}

	public int total() {
		return this.commands.size();
	}

	public int currentLine() {
		return this.running && this.next > 0 ? this.commands.get(this.next - 1).line() : -1;
	}

	public long version() {
		return this.version;
	}

	private void tick(ClientTickEvent event) {
		if (!this.running) {
			return;
		}
		if (!event.inWorld()) {
			this.halt();
			return;
		}
		if (this.wait > 0) {
			this.wait--;
			return;
		}
		ScriptLine command = this.commands.get(this.next++);
		this.ctx.client().commands().execute(command.command());
		if (this.settings.progress()) {
			this.ctx.client().chat().actionBar(this.ctx.tr("progress", this.next, this.commands.size(), command.command()));
		}
		this.wait = this.delay - 1;
		this.version++;
		if (this.next >= this.commands.size()) {
			this.finish(true);
		}
	}

	private void halt() {
		if (this.running) {
			this.running = false;
			this.version++;
		}
	}

	private void finish(boolean complete) {
		this.halt();
		this.ctx.client().chat().message(complete ? this.ctx.tr("finished", this.script, this.next) : this.ctx.tr("stopped", this.script, this.next, this.commands.size()));
	}
}
