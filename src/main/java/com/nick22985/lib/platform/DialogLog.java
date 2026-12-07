package com.nick22985.lib.platform;

import java.util.ArrayList;
import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class DialogLog {
	private static final int LIMIT = 50;

	private final List<CapturedDialog> dialogs = new ArrayList<>();

	public synchronized void add(String title, String json) {
		this.dialogs.removeIf(dialog -> dialog.json().equals(json));
		this.dialogs.add(0, new CapturedDialog(title, json, System.currentTimeMillis()));
		while (this.dialogs.size() > LIMIT) {
			this.dialogs.remove(this.dialogs.size() - 1);
		}
	}

	public synchronized List<CapturedDialog> list() {
		return List.copyOf(this.dialogs);
	}
}
