package com.nick22985.forensics.api.source;

import java.util.Locale;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public enum RuleKind {
	EDIT,
	COORDS,
	HEADER,
	PAGE,
	SUM,
	TELEPORT,
	END;

	public static RuleKind byName(String name) {
		try {
			return valueOf(name.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
