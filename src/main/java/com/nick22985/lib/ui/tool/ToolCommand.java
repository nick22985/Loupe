package com.nick22985.lib.ui.tool;

import com.nick22985.lib.command.ArgSpec;
import com.nick22985.lib.command.CommandContext;
import com.nick22985.lib.command.CommandException;
import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.module.Registry;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.UiHost;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class ToolCommand {
	private static final int OPEN_DELAY = 1;
	private final Kernel kernel;
	private final Registry<ToolTab> tools;

	public ToolCommand(Kernel kernel) {
		this.kernel = kernel;
		this.tools = kernel.registries().get(ToolTab.REGISTRY);
	}

	public void register() {
		List<String> ids = this.tools.ids();
		if (ids.isEmpty()) {
			return;
		}
		this.kernel.platform().client().commands().register(CommandNode.literal("tools").executes(context -> this.open(this.fallback()))
			.then(CommandNode.argument("tool", ArgSpec.choice(ids)).executes(this::openNamed)));
	}

	private void openNamed(CommandContext context) throws CommandException {
		String id = context.string("tool");
		ToolTab tool = this.tools.get(id).orElse(null);
		if (tool == null) {
			throw new CommandException(Text.translatable("nick22985lib.tools.unknown", id, String.join(", ", this.tools.ids())));
		}
		this.open(tool);
	}

	private ToolTab fallback() {
		UiHost host = this.kernel.platform().client().screens().host();
		ToolTab last = host.lastTool();
		if (last != null && last.available()) {
			return last;
		}
		List<ToolTab> all = this.tools.values();
		for (ToolTab tool : all) {
			if (tool.available()) {
				return tool;
			}
		}
		return all.get(0);
	}

	private void open(ToolTab tool) throws CommandException {
		Text reason = tool.unavailable().get();
		if (reason != null) {
			throw new CommandException(reason);
		}
		this.kernel.platform().scheduler().later(OPEN_DELAY, tool.open());
	}
}
