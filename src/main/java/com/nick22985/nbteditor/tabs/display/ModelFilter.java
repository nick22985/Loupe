package com.nick22985.nbteditor.tabs.display;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public enum ModelFilter {
	ALL("all", null),
	BIG("big", ModelFlag.BIG),
	DUPLICATE("duplicate", ModelFlag.DUPLICATE),
	ANIMATED("animated", ModelFlag.ANIMATED),
	MISSING("missing", ModelFlag.MISSING);

	private final String id;
	private final ModelFlag flag;

	ModelFilter(String id, ModelFlag flag) {
		this.id = id;
		this.flag = flag;
	}

	public String id() {
		return this.id;
	}

	public ModelFlag flag() {
		return this.flag;
	}
}
