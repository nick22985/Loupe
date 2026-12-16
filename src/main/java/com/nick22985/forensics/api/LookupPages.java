package com.nick22985.forensics.api;

import com.nick22985.forensics.api.source.PageInfo;
import com.nick22985.forensics.api.source.ParseResult;
import java.util.function.Consumer;

/**
 * @author nick22985 Created on 12/13/26 for NBT-Editor
 */
public final class LookupPages implements Consumer<ParseResult> {
	private int page;
	private int pages;

	@Override
	public void accept(ParseResult result) {
		if (result instanceof PageInfo info) {
			this.page = info.page();
			this.pages = info.pages();
		}
	}

	public int page() {
		return this.page;
	}

	public boolean more() {
		return this.page > 0 && this.page < this.pages;
	}
}
