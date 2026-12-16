package com.nick22985.lib.update;

import java.util.List;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public record Release(String version, String name, String notes, String page, boolean prerelease, List<ReleaseAsset> assets) {
	public ReleaseAsset asset(String name) {
		for (ReleaseAsset asset : this.assets) {
			if (asset.name().equals(name)) {
				return asset;
			}
		}
		return null;
	}
}
