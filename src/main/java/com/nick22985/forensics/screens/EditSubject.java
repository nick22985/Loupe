package com.nick22985.forensics.screens;

/**
 * @author nick22985 Created on 12/13/26 for NBT-Editor
 */
public record EditSubject(String block, String item, int count) {
	public boolean any() {
		return this.block == null && this.item == null;
	}
}
