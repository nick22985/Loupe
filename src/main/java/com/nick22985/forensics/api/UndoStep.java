package com.nick22985.forensics.api;

import com.nick22985.lib.text.Text;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record UndoStep(Text label, Runnable restore) {
}
