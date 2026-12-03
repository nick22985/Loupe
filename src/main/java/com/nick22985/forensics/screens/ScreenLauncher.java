package com.nick22985.forensics.screens;

import com.nick22985.forensics.api.ForensicsTab;
import com.nick22985.lib.module.ModuleContext;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class ScreenLauncher {
	public static final String FIRST = "lookup";
	private final ModuleContext ctx;
	private String tab = FIRST;

	public ScreenLauncher(ModuleContext ctx) {
		this.ctx = ctx;
	}

	public void open() {
		this.open(this.tab);
	}

	public void open(String tab) {
		if (this.tabs().contains(tab)) {
			this.tab = tab;
		}
		this.ctx.client().screens().open(new ForensicsScreen(this.ctx, this, this.tab));
	}

	public List<String> tabs() {
		return this.ctx.registry(ForensicsTab.REGISTRY).ids();
	}

	public void remember(String tab) {
		this.tab = tab;
	}
}
