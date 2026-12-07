package com.nick22985.designer.template;

import com.nick22985.designer.model.Design;
import com.nick22985.designer.model.Part;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record Rendered(Design design, Map<Part, Part> origins) {
	public Part origin(Part part) {
		Part origin = this.origins.get(part);
		return origin == null ? part : origin;
	}
}
