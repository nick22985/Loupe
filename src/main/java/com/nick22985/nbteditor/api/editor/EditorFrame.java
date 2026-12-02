package com.nick22985.nbteditor.api.editor;

import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.UiScreen;
import com.nick22985.lib.ui.Widget;
import com.nick22985.lib.ui.widget.Button;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public interface EditorFrame {
	EditorSession session();

	UiScreen screen();

	int bodyX();

	int bodyY();

	int bodyWidth();

	int bodyHeight();

	int mainWidth();

	int sideX();

	int sideWidth();

	<T extends Widget> T add(T widget);

	Button footerButton(Text label, Runnable onPress);

	void status(Text status);

	void rebuild();
}
