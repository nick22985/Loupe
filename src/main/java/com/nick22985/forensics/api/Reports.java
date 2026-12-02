package com.nick22985.forensics.api;

import java.io.IOException;
import java.nio.file.Path;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public interface Reports {
	Path create(String name, boolean screenshot) throws IOException;
}
