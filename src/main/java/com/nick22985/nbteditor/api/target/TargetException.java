package com.nick22985.nbteditor.api.target;

import com.nick22985.lib.text.Text;
import com.nick22985.lib.text.TextException;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public class TargetException extends TextException {
	public TargetException(Text reason) {
		super(reason);
	}

	public TargetException(Text reason, Throwable cause) {
		super(reason, cause);
	}
}
