package com.nick22985.nbteditor.api.data;

import com.nick22985.lib.nbt.CompoundTag;
import com.nick22985.nbteditor.api.target.SubjectKind;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public record ExportData(SubjectKind kind, CompoundTag tag, int dataVersion) {
}
