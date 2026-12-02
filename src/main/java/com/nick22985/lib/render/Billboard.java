package com.nick22985.lib.render;

import com.nick22985.lib.platform.Position;
import com.nick22985.lib.text.Text;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record Billboard(Position position, Text text, int foreground, int background, float scale) {
}
