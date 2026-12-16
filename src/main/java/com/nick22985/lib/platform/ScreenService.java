package com.nick22985.lib.platform;

import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.HoveredItem;
import com.nick22985.lib.ui.UiHost;
import com.nick22985.lib.ui.UiScreen;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public interface ScreenService {
	UiHost host();

	void open(UiScreen screen);

	void closeAll();

	void openInventory();

	boolean anyOpen();

	boolean atTitle();

	UiScreen current();

	HoveredItem hovered();

	void toast(Text title, Text message);
}
