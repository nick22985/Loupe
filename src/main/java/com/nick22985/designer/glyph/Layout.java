package com.nick22985.designer.glyph;

import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record Layout(List<Piece> pieces, int frame, List<Section> sections) {
	public Layout(List<Piece> pieces, int frame) {
		this(pieces, frame, List.of());
	}
}
