package com.nick22985.forensics.screens;

import com.nick22985.lib.ui.widget.Button;
import java.util.function.BooleanSupplier;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record ScreenToggle(Button button, BooleanSupplier state) {
}
