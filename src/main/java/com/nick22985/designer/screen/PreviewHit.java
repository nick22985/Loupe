package com.nick22985.designer.screen;

import com.nick22985.designer.model.Part;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record PreviewHit(int x, int y, int width, int height, Part part) {
	public boolean contains(double mouseX, double mouseY) {
		return mouseX >= this.x && mouseX < this.x + this.width && mouseY >= this.y && mouseY < this.y + this.height;
	}
}
