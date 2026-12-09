package com.nick22985.lib.platform;

import java.util.Collection;
import java.util.OptionalLong;

/**
 * @author nick22985 Created on 12/9/26 for NBT-Editor
 */
public interface ViewService {
	void reveal(Collection<String> blockIds);

	void revealEntities(boolean enabled);

	void fullbright(boolean enabled);

	void dayTime(OptionalLong ticks);

	void zoom(double factor, boolean smooth);
}
