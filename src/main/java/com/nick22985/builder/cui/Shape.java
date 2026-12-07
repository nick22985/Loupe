package com.nick22985.builder.cui;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public enum Shape {
	CUBOID("cuboid"),
	POLYGON("polygon2d"),
	ELLIPSOID("ellipsoid"),
	CYLINDER("cylinder"),
	POLYHEDRON("polyhedron");

	private final String cuiName;

	Shape(String cuiName) {
		this.cuiName = cuiName;
	}

	public String cuiName() {
		return this.cuiName;
	}

	public static Shape from(String cuiName) {
		for (Shape shape : values()) {
			if (shape.cuiName.equalsIgnoreCase(cuiName)) {
				return shape;
			}
		}
		return null;
	}
}
