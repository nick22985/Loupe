package com.nick22985.lib.ui.tool;

import com.nick22985.lib.module.RegistryKey;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.UiScreen;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record ToolTab(Text label, Predicate<UiScreen> current, Runnable open, Supplier<Text> unavailable) {
	public static final RegistryKey<ToolTab> REGISTRY = RegistryKey.of("tool_tab", ToolTab.class);

	public static ToolTab of(Text label, Class<? extends UiScreen> screen, Runnable open) {
		return new ToolTab(label, screen::isInstance, open, () -> null);
	}

	public ToolTab unavailableWhen(Supplier<Text> reason) {
		return new ToolTab(this.label, this.current, this.open, reason);
	}

	public boolean available() {
		return this.unavailable.get() == null;
	}
}
