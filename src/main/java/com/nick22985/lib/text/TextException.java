package com.nick22985.lib.text;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public class TextException extends RuntimeException {
	private final Text reason;

	public TextException(Text reason) {
		super(reason.plain());
		this.reason = reason;
	}

	public TextException(Text reason, Throwable cause) {
		super(reason.plain(), cause);
		this.reason = reason;
	}

	public Text reason() {
		return this.reason;
	}
}
