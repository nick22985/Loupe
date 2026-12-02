package com.nick22985.forensics.api;

import com.nick22985.lib.module.RegistryKey;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.Rect;
import java.nio.file.Path;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public interface ForensicsTab {
	RegistryKey<ForensicsTab> REGISTRY = RegistryKey.of("forensics_tab", ForensicsTab.class);

	String id();

	Text title();

	default boolean needsSession() {
		return true;
	}

	long revision();

	void build(TabHost host, Rect area);

	void refresh();

	default boolean dropped(List<Path> paths) {
		return false;
	}
}
