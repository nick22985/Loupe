package com.nick22985.packtools.util;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.platform.PackFile;
import com.nick22985.lib.util.JsonUtil;
import com.nick22985.packtools.PackIssue;
import com.nick22985.packtools.PackIssueTotal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PackIssueUtil {
	public static final int LARGE_SIDE = 1024;
	public static final long STREAM_BYTES = 256L * 1024L;
	public static final long BLOATED_BYTES = 4096L;
	public static final int KEEP = 10;
	public static final int DUPLICATE_PATHS = 6;

	private PackIssueUtil() {
	}

	public static List<PackIssue> find(List<PackFile> files) {
		Map<String, PackFile> byPath = new HashMap<>();
		for (PackFile file : files) {
			byPath.put(file.path(), file);
		}
		List<PackIssue> issues = new ArrayList<>();
		Map<String, List<PackFile>> copies = new LinkedHashMap<>();
		Map<String, List<PackFile>> configs = new LinkedHashMap<>();
		for (PackFile file : files) {
			String path = file.path();
			String folder = PackSummaryUtil.folder(path);
			boolean texture = folder.equals("textures") && path.endsWith(".png");
			if (texture && file.width() > 0 && file.height() > 0) {
				long decoded = (long) file.width() * file.height() * 4L;
				if (Math.max(file.width(), file.height()) > LARGE_SIDE) {
					issues.add(new PackIssue(PackIssue.LARGE, List.of(path), file.width(), file.height(), decoded, 0));
				}
				if (file.size() >= BLOATED_BYTES && file.size() > decoded) {
					issues.add(new PackIssue(PackIssue.BLOATED, List.of(path), file.width(), file.height(), file.size(), decoded));
				}
				PackFile meta = byPath.get(path + ".mcmeta");
				int frames = meta == null ? 0 : PackIssueUtil.frames(meta.text(), file.width(), file.height());
				if (frames > 1) {
					issues.add(new PackIssue(PackIssue.ANIMATED, List.of(path), file.width(), file.height(), decoded, frames));
				}
			}
			if (file.size() > 0 && file.hash() != 0 && !path.endsWith(".mcmeta")) {
				if (path.endsWith(".json")) {
					configs.computeIfAbsent(String.valueOf(file.hash()), key -> new ArrayList<>()).add(file);
				} else {
					copies.computeIfAbsent(file.hash() + ":" + file.size(), key -> new ArrayList<>()).add(file);
				}
			}
			if (path.startsWith("minecraft:shaders/core/") || path.startsWith("minecraft:shaders/include/")) {
				issues.add(new PackIssue(PackIssue.SHADERS, List.of(path), 0, 0, file.size(), 0));
			}
			if (path.endsWith(":sounds.json")) {
				issues.addAll(PackIssueUtil.unstreamed(file, byPath));
			}
			if (folder.equals("atlases") && path.endsWith(".json")) {
				issues.addAll(PackIssueUtil.atlasSources(file, files));
			}
		}
		PackIssueUtil.copies(issues, PackIssue.DUPLICATE, copies);
		PackIssueUtil.copies(issues, PackIssue.DUPLICATE_CONFIG, configs);
		return issues;
	}

	private static void copies(List<PackIssue> issues, String kind, Map<String, List<PackFile>> groups) {
		for (List<PackFile> group : groups.values()) {
			if (group.size() < 2) {
				continue;
			}
			List<String> paths = new ArrayList<>();
			long wasted = 0;
			for (PackFile file : group) {
				if (paths.size() < DUPLICATE_PATHS) {
					paths.add(file.path());
				}
				wasted += file.size();
			}
			PackFile first = group.get(0);
			issues.add(new PackIssue(kind, List.copyOf(paths), first.width(), first.height(), wasted - first.size(), group.size()));
		}
	}

	public static List<PackIssueTotal> totals(List<PackIssue> issues) {
		List<PackIssueTotal> totals = new ArrayList<>();
		for (String kind : PackIssue.KINDS) {
			int count = 0;
			long bytes = 0;
			for (PackIssue issue : issues) {
				if (issue.kind().equals(kind)) {
					count++;
					bytes += issue.bytes();
				}
			}
			if (count > 0) {
				totals.add(new PackIssueTotal(kind, count, bytes));
			}
		}
		return List.copyOf(totals);
	}

	public static List<PackIssue> keep(List<PackIssue> issues) {
		List<PackIssue> out = new ArrayList<>();
		for (String kind : PackIssue.KINDS) {
			List<PackIssue> ofKind = new ArrayList<>();
			for (PackIssue issue : issues) {
				if (issue.kind().equals(kind)) {
					ofKind.add(issue);
				}
			}
			ofKind.sort(Comparator.comparingLong(PackIssue::bytes).reversed().thenComparing(issue -> issue.paths().get(0)));
			out.addAll(ofKind.subList(0, Math.min(KEEP, ofKind.size())));
		}
		return List.copyOf(out);
	}

	public static int frames(String mcmeta, int width, int height) {
		if (mcmeta == null) {
			return 0;
		}
		Object root;
		try {
			root = JsonUtil.parse(mcmeta, true);
		} catch (JsonException e) {
			return 0;
		}
		if (!(root instanceof Map<?, ?> map) || !(map.get("animation") instanceof Map<?, ?> animation)) {
			return 0;
		}
		int side = Math.min(width, height);
		int frameWidth = animation.get("width") instanceof Number number ? number.intValue() : side;
		int frameHeight = animation.get("height") instanceof Number number ? number.intValue() : side;
		if (frameWidth <= 0 || frameHeight <= 0) {
			return 0;
		}
		return (width / frameWidth) * (height / frameHeight);
	}

	private static List<PackIssue> unstreamed(PackFile file, Map<String, PackFile> byPath) {
		List<PackIssue> issues = new ArrayList<>();
		if (file.text() == null) {
			return issues;
		}
		Object root;
		try {
			root = JsonUtil.parse(file.text(), true);
		} catch (JsonException e) {
			return issues;
		}
		if (!(root instanceof Map<?, ?> events)) {
			return issues;
		}
		String namespace = file.path().substring(0, file.path().indexOf(':'));
		Set<String> seen = new LinkedHashSet<>();
		for (Map.Entry<?, ?> event : events.entrySet()) {
			if (!(event.getValue() instanceof Map<?, ?> definition) || !(definition.get("sounds") instanceof List<?> sounds)) {
				continue;
			}
			for (Object sound : sounds) {
				String name;
				if (sound instanceof String text) {
					name = text;
				} else if (sound instanceof Map<?, ?> entry && entry.get("name") instanceof String text && !Boolean.TRUE.equals(entry.get("stream"))
					&& !String.valueOf(entry.get("type")).equals("event")) {
					name = text;
				} else {
					continue;
				}
				String id = name.contains(":") ? name : namespace + ":" + name;
				int colon = id.indexOf(':');
				String path = id.substring(0, colon) + ":sounds/" + id.substring(colon + 1) + ".ogg";
				PackFile ogg = byPath.get(path);
				if (ogg != null && ogg.size() >= STREAM_BYTES && seen.add(path)) {
					issues.add(new PackIssue(PackIssue.UNSTREAMED, List.of(path, String.valueOf(event.getKey())), 0, 0, ogg.size(), 0));
				}
			}
		}
		return issues;
	}

	private static List<PackIssue> atlasSources(PackFile file, List<PackFile> files) {
		List<PackIssue> issues = new ArrayList<>();
		if (file.text() == null) {
			return issues;
		}
		Object root;
		try {
			root = JsonUtil.parse(file.text(), true);
		} catch (JsonException e) {
			return issues;
		}
		if (!(root instanceof Map<?, ?> map) || !(map.get("sources") instanceof List<?> sources)) {
			return issues;
		}
		for (Object item : sources) {
			if (!(item instanceof Map<?, ?> source) || !String.valueOf(source.get("type")).replace("minecraft:", "").equals("directory")
				|| !(source.get("source") instanceof String folder)) {
				continue;
			}
			String prefix = folder.isEmpty() ? "textures/" : "textures/" + folder + "/";
			int count = 0;
			long bytes = 0;
			for (PackFile texture : files) {
				String path = texture.path();
				if (path.endsWith(".png") && path.substring(path.indexOf(':') + 1).startsWith(prefix) && texture.width() > 0 && texture.height() > 0) {
					count++;
					bytes += (long) texture.width() * texture.height() * 4L;
				}
			}
			issues.add(new PackIssue(PackIssue.ATLAS, List.of(file.path(), folder), 0, 0, bytes, count));
		}
		return issues;
	}
}
