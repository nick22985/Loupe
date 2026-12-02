package com.nick22985.forensics.api;

import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public interface Display {
	boolean shown();

	void shown(boolean shown);

	void redraw();

	List<String> layers();

	boolean layer(String layer);

	void layer(String layer, boolean on);
}
