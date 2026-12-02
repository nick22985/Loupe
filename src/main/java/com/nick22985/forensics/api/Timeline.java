package com.nick22985.forensics.api;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public interface Timeline {
	boolean active();

	boolean applied(Edit edit);

	long revision();
}
