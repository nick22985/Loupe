package com.nick22985.lib.fabric.keybind;

import com.mojang.blaze3d.platform.InputConstants;
import com.nick22985.lib.fabric.mixin.OptionsAccessor;
import com.nick22985.lib.fabric.util.McIdUtil;
import com.nick22985.lib.fabric.util.McInputUtil;
import com.nick22985.lib.keybind.Keybind;
import com.nick22985.lib.keybind.KeybindService;
import com.nick22985.lib.keybind.KeybindSpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
//? if >=26.1 {
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
//?} else
//import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;

/**
 * @author nick22985 Created on 11/20/26 for NBT-Editor
 */
public final class FabricKeybindService implements KeybindService {
	private static final String SAVED_PREFIX = "key_";

	private final Map<String, FabricKeybind> keybinds = new HashMap<>();
	private Map<String, String> saved;
	//? if >=1.21.9
	private final Map<String, KeyMapping.Category> categories = new HashMap<>();

	@Override
	public Keybind register(KeybindSpec spec) {
		FabricKeybind existing = this.keybinds.get(spec.translationKey());
		if (existing != null) {
			return existing;
		}
		int key = spec.defaultKey() == KeybindSpec.UNBOUND ? InputConstants.UNKNOWN.getValue() : McInputUtil.toNative(spec.defaultKey());
		//? if >=1.21.9 {
		KeyMapping.Category category = this.categories.computeIfAbsent(spec.namespace() + ":" + spec.category(), name -> KeyMapping.Category.register(McIdUtil.of(spec.namespace(), spec.category())));
		//?} else
		//String category = "key.category." + spec.namespace() + "." + spec.category();
		KeyMapping mapping = new KeyMapping(spec.translationKey(), InputConstants.Type.KEYBOARD, key, category);
		Minecraft client = Minecraft.getInstance();
		if (client != null && client.options != null) {
			this.attach(client, mapping);
		} else {
			//? if >=26.1 {
			KeyMappingHelper.registerKeyMapping(mapping);
			//?} else
			//KeyBindingHelper.registerKeyBinding(mapping);
		}
		FabricKeybind keybind = new FabricKeybind(spec, mapping);
		this.keybinds.put(spec.translationKey(), keybind);
		return keybind;
	}

	private void attach(Minecraft client, KeyMapping mapping) {
		Options options = client.options;
		KeyMapping[] all = Arrays.copyOf(options.keyMappings, options.keyMappings.length + 1);
		all[all.length - 1] = mapping;
		((OptionsAccessor) options).nick22985lib$keyMappings(all);
		String saved = this.saved(client).get(mapping.getName());
		if (saved != null) {
			try {
				mapping.setKey(InputConstants.getKey(saved));
			} catch (RuntimeException e) {
				mapping.setKey(mapping.getDefaultKey());
			}
		}
		KeyMapping.resetMapping();
	}

	private Map<String, String> saved(Minecraft client) {
		if (this.saved != null) {
			return this.saved;
		}
		this.saved = new HashMap<>();
		try {
			for (String line : Files.readAllLines(client.gameDirectory.toPath().resolve("options.txt"), StandardCharsets.UTF_8)) {
				int split = line.indexOf(':', SAVED_PREFIX.length());
				if (line.startsWith(SAVED_PREFIX) && split > 0) {
					this.saved.put(line.substring(SAVED_PREFIX.length(), split), line.substring(split + 1));
				}
			}
		} catch (IOException e) {
			return this.saved;
		}
		return this.saved;
	}
}
