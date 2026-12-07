package com.nick22985.lib.ui.container;

import com.nick22985.lib.text.Text;

/**
 * @author nick22985 Created on 12/6/26 for NBT-Editor
 */
public record ContainerInfo(int syncId, int revision, Text title, String titleJson) {
}
