package com.nick22985.lib.platform;

import java.util.List;
import java.util.function.Consumer;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public interface DialogService {
	boolean supported();

	String open(String json, Consumer<DialogPreviewEvent> listener);

	List<CapturedDialog> captured();
}
