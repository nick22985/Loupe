package com.nick22985.lib.ui.settings;

import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.tool.ToolTab;
import com.nick22985.lib.update.UpdateChecker;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class SettingsCommand {
	private static final String OWNER = "lib";
	private static final String ID = "settings";
	private static final String COMMAND = "loupe";
	private static final String UPDATE = "update";
	private static final int ORDER = 1000;
	private static final int OPEN_DELAY = 1;

	private final Kernel kernel;

	public SettingsCommand(Kernel kernel) {
		this.kernel = kernel;
	}

	public void register() {
		this.kernel.registries().get(ToolTab.REGISTRY).register(OWNER, ID, ToolTab.of(Text.translatable("nick22985lib.settings.tool"), SettingsScreen.class, this::open), ORDER);
		CommandNode root = CommandNode.literal(COMMAND).executes(context -> this.kernel.platform().scheduler().later(OPEN_DELAY, this::open));
		this.kernel.services().find(UpdateChecker.class).ifPresent(updates -> root.then(CommandNode.literal(UPDATE).executes(context -> this.kernel.platform().scheduler().later(OPEN_DELAY, updates::checkNow))));
		this.kernel.platform().client().commands().register(root);
	}

	private void open() {
		this.kernel.platform().client().screens().open(new SettingsScreen(this.kernel));
	}
}
