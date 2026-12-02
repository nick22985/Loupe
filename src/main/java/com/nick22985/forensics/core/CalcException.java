package com.nick22985.forensics.core;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class CalcException extends Exception {
	private final int position;

	public CalcException(String message, int position) {
		super(message);
		this.position = position;
	}

	public int position() {
		return this.position;
	}
}
