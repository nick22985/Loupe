package com.nick22985.forensics.api;

import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.UiHost;
import com.nick22985.lib.ui.UiScreen;
import com.nick22985.lib.ui.Widget;
import com.nick22985.lib.ui.widget.Button;
import com.nick22985.lib.ui.widget.Label;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public interface TabHost {
	<T extends Widget> T add(T widget);

	UiHost host();

	UiScreen screen();

	Session session();

	String selected();

	void select(String id);

	Button footer(Text label, Runnable onPress);

	Label footerNote(Supplier<Text> text);

	void rebuild();

	void close();
}
