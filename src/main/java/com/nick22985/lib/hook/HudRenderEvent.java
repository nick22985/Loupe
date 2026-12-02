package com.nick22985.lib.hook;

import com.nick22985.lib.ui.Canvas;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record HudRenderEvent(Canvas canvas, float partialTick) {
}
