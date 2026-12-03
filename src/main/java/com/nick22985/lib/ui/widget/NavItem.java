package com.nick22985.lib.ui.widget;

import com.nick22985.lib.text.Text;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record NavItem(String id, Text label, Text group, Supplier<String> badge) {
	public static NavItem of(String id, Text label, Text group) {
		return new NavItem(id, label, group, () -> null);
	}

	public NavItem badge(Supplier<String> badge) {
		return new NavItem(this.id, this.label, this.group, badge);
	}
}
