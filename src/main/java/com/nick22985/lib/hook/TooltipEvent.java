package com.nick22985.lib.hook;

import com.nick22985.lib.platform.GameItem;
import com.nick22985.lib.text.Text;
import java.util.List;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public record TooltipEvent(GameItem item, List<Text> lines, boolean advanced) {
}
