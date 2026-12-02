package com.nick22985.nbteditor.editor.nbt;

import com.nick22985.lib.nbt.NbtPath;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public record InsertPoint(NbtPath container, int index) {
}
