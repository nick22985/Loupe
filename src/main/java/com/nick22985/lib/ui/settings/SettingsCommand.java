package com.nick22985.lib.ui.settings;

import com.nick22985.lib.command.CommandNode;
import com.nick22985.lib.module.Kernel;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.tool.ToolTab;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class SettingsCommand {
	private static final String OWNER = "lib";
	private static final String ID = "settings";
	private static final String COMMAND = "loupe";
	private static final int ORDER = 1000;
	private static final int OPEN_DELAY = 1;

	private final Kernel kernel;

	public SettingsCommand(Kernel kernel) {
		this.kernel = kernel;
	}

	public void register() {
		this.kernel.registries().get(ToolTab.REGISTRY).register(OWNER, ID, ToolTab.of(Text.translatable("nick22985lib.settings.tool"), SettingsScreen.class, this::open), ORDER);
		this.kernel.platform().client().commands().register(CommandNode.literal(COMMAND).executes(context -> this.kernel.platform().scheduler().later(OPEN_DELAY, this::open)));
	}

	private void open() {
		this.kernel.platform().client().screens().open(new SettingsScreen(this.kernel));
	}
}
