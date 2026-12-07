package com.nick22985.lib.fabric.util;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.packs.PackResources;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class McPackUtil {
	private McPackUtil() {
	}

	public static List<String> ids(List<PackResources> packs) {
		List<String> out = new ArrayList<>();
		for (PackResources pack : packs) {
			//? if >=1.19.3 {
			out.add(0, pack.packId());
			//?} else {
			/*out.add(0, pack.getName());
			*///?}
		}
		return out;
	}
}
