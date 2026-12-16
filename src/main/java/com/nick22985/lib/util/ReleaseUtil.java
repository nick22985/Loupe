package com.nick22985.lib.util;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.platform.ModFile;
import com.nick22985.lib.update.Release;
import com.nick22985.lib.update.ReleaseAsset;
import com.nick22985.lib.update.UpdateFile;
import com.nick22985.lib.update.UpdatePlan;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public final class ReleaseUtil {
	public static final String BUNDLE = "loupe";
	private static final String SHA256 = "sha256:";

	private ReleaseUtil() {
	}

	public static List<Release> parse(String json) throws JsonException {
		Object root = JsonUtil.parse(json, true);
		if (!(root instanceof List<?> entries)) {
			throw new JsonException("Expected a list of releases", 0);
		}
		List<Release> releases = new ArrayList<>();
		for (Object entry : entries) {
			if (!(entry instanceof Map<?, ?> release) || Boolean.TRUE.equals(release.get("draft"))) {
				continue;
			}
			String tag = ReleaseUtil.text(release.get("tag_name"));
			if (tag.isEmpty()) {
				continue;
			}
			List<ReleaseAsset> assets = new ArrayList<>();
			if (release.get("assets") instanceof List<?> list) {
				for (Object item : list) {
					if (item instanceof Map<?, ?> asset) {
						String digest = ReleaseUtil.text(asset.get("digest"));
						String sha256 = digest.startsWith(SHA256) ? digest.substring(SHA256.length()) : null;
						long size = asset.get("size") instanceof Number number ? number.longValue() : -1;
						assets.add(new ReleaseAsset(ReleaseUtil.text(asset.get("name")), ReleaseUtil.text(asset.get("browser_download_url")), size, sha256));
					}
				}
			}
			String name = ReleaseUtil.text(release.get("name"));
			releases.add(new Release(VersionUtil.base(tag), name.isEmpty() ? tag : name, ReleaseUtil.text(release.get("body")), ReleaseUtil.text(release.get("html_url")), Boolean.TRUE.equals(release.get("prerelease")), List.copyOf(assets)));
		}
		return releases;
	}

	public static Release latest(List<Release> releases, String current, boolean prereleases) {
		Release best = null;
		for (Release release : releases) {
			if (release.prerelease() && !prereleases) {
				continue;
			}
			if (VersionUtil.newer(release.version(), current) && (best == null || VersionUtil.newer(release.version(), best.version()))) {
				best = release;
			}
		}
		return best;
	}

	public static UpdatePlan plan(Release release, List<ModFile> installed) {
		List<UpdateFile> files = new ArrayList<>();
		List<String> missing = new ArrayList<>();
		List<Path> bundled = new ArrayList<>();
		ReleaseAsset bundle = release.asset(BUNDLE + "-" + release.version() + ".jar");
		boolean bundling = bundle != null && !bundle.url().isEmpty();
		boolean outdated = false;
		for (ModFile mod : installed) {
			if (mod.path() == null) {
				continue;
			}
			boolean newer = VersionUtil.newer(release.version(), mod.version());
			if (bundling) {
				bundled.add(mod.path());
				outdated |= newer;
				continue;
			}
			if (!newer) {
				continue;
			}
			String build = VersionUtil.build(mod.version());
			ReleaseAsset asset = build.isEmpty() ? null : release.asset(mod.id() + "-" + release.version() + "+" + build + ".jar");
			if (asset == null || asset.url().isEmpty()) {
				missing.add(mod.id());
				continue;
			}
			files.add(new UpdateFile(List.of(mod.path()), asset, mod.path().resolveSibling(asset.name())));
		}
		if (outdated) {
			files.add(new UpdateFile(List.copyOf(bundled), bundle, bundled.get(0).resolveSibling(bundle.name())));
		}
		return new UpdatePlan(release, List.copyOf(files), List.copyOf(missing));
	}

	public static List<String> notes(String markdown) {
		List<String> lines = new ArrayList<>();
		for (String raw : markdown.replace("\r", "").split("\n")) {
			String line = raw.strip();
			while (line.startsWith("#")) {
				line = line.substring(1).strip();
			}
			if (line.startsWith("- ") || line.startsWith("* ")) {
				line = "• " + line.substring(2);
			}
			line = line.replace("**", "").replace("`", "");
			if (!line.isEmpty() || !lines.isEmpty() && !lines.get(lines.size() - 1).isEmpty()) {
				lines.add(line);
			}
		}
		while (!lines.isEmpty() && lines.get(lines.size() - 1).isEmpty()) {
			lines.remove(lines.size() - 1);
		}
		return lines;
	}

	private static String text(Object value) {
		return value instanceof String string ? string : "";
	}
}
