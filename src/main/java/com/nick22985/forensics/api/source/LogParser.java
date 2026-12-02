package com.nick22985.forensics.api.source;

import com.nick22985.forensics.api.Edit;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public interface LogParser {
	List<ParseResult> accept(ChatLine line);

	void reset();

	Edit waiting();
}
