package com.nick22985.lib.fabric.keybind;

import com.nick22985.lib.fabric.util.McInputUtil;
import com.nick22985.lib.fabric.util.McTextUtil;
import com.nick22985.lib.keybind.Keybind;
import com.nick22985.lib.keybind.KeybindSpec;
import com.nick22985.lib.text.Text;
import com.nick22985.lib.ui.KeyInput;
import net.minecraft.client.KeyMapping;
//? if >=1.21.9
import net.minecraft.client.input.KeyEvent;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class FabricKeybind implements Keybind {
	private final KeybindSpec spec;
	private final KeyMapping mapping;

	public FabricKeybind(KeybindSpec spec, KeyMapping mapping) {
		this.spec = spec;
		this.mapping = mapping;
	}

	public KeyMapping mapping() {
		return this.mapping;
	}

	@Override
	public KeybindSpec spec() {
		return this.spec;
	}

	@Override
	public boolean isDown() {
		return this.mapping.isDown();
	}

	@Override
	public boolean consumeClick() {
		return this.mapping.consumeClick();
	}

	@Override
	public boolean matches(KeyInput input) {
		int nativeKey = McInputUtil.toNative(input.key());
		//? if >=26.4 {
		/*return this.mapping.matches(new KeyEvent(nativeKey, input.scanCode(), 0, false));
		*///?} else if >=1.21.9 {
		return this.mapping.matches(new KeyEvent(nativeKey, input.scanCode(), 0));
		//?} else
		//return this.mapping.matches(nativeKey, input.scanCode());
	}

	@Override
	public Text boundKey() {
		return McTextUtil.fromMc(this.mapping.getTranslatedKeyMessage());
	}
}
