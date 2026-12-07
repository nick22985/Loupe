package com.nick22985.packtools.util;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.platform.PackContents;
import com.nick22985.lib.platform.PackFile;
import com.nick22985.lib.util.JsonUtil;
import com.nick22985.lib.util.PackRefUtil;
import com.nick22985.lib.util.PngUtil;
import com.nick22985.lib.util.TextureAnimationUtil;
import com.nick22985.packtools.PackContext;
import com.nick22985.packtools.PackIssue;
import com.nick22985.packtools.PackIssueTotal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PackIssueUtil {
	public static final long STREAM_BYTES = 256L * 1024L;
	public static final long BLOATED_BYTES = 4096L;
	public static final int KEEP = 10;
	public static final int DUPLICATE_PATHS = 6;
	public static final Set<String> JUNK_NAMES = Set.of(".ds_store", "thumbs.db", "desktop.ini", ".gitignore", ".gitattributes");
	public static final Set<String> JUNK_FOLDERS = Set.of("__macosx", ".git", ".idea", ".vscode", ".svn");
	public static final Set<String> JUNK_EXTENSIONS = Set.of("psd", "xcf", "kra", "ase", "aseprite", "pdn", "blend", "blend1", "bbmodel", "bak", "tmp", "orig", "log", "zip", "rar",
		"7z", "exe", "bat", "sh", "py", "jar");

	private PackIssueUtil() {
	}

	public static List<PackIssue> find(List<PackFile> files) {
		return PackIssueUtil.find(new PackContents("", "", "", files, null), PackContext.EMPTY);
	}

	public static List<PackIssue> find(PackContents pack, PackContext context) {
		List<PackFile> files = pack.files();
		Map<String, PackFile> byPath = new HashMap<>();
		Set<String> used = new HashSet<>(context.refs());
		for (PackFile file : files) {
			byPath.put(file.path(), file);
			used.addAll(file.refs());
		}
		List<PackIssue> issues = new ArrayList<>();
		Map<String, List<PackFile>> copies = new LinkedHashMap<>();
		Map<String, List<PackFile>> configs = new LinkedHashMap<>();
		Map<String, List<String>> missing = new LinkedHashMap<>();
		for (PackFile file : files) {
			String path = file.path();
			String folder = PackSummaryUtil.folder(path);
			boolean texture = folder.equals("textures") && path.endsWith(".png");
			if (texture && file.width() > 0 && file.height() > 0) {
				long decoded = (long) file.width() * file.height() * 4L;
				if (PngUtil.big(file.width(), file.height())) {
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
			if (file.error() != null) {
				issues.add(new PackIssue(PackIssue.BROKEN, List.of(path, file.error()), 0, 0, file.size(), 0));
			}
			if (file.channels() > 1 && !path.substring(path.indexOf(':') + 1).startsWith("sounds/music/")) {
				issues.add(new PackIssue(PackIssue.STEREO, List.of(path), 0, 0, file.size(), file.channels()));
			}
			Long vanilla = pack.vanilla().get(path);
			if (vanilla != null && vanilla == file.hash() && file.size() > 0) {
				issues.add(new PackIssue(PackIssue.VANILLA, List.of(path), file.width(), file.height(), file.size(), 0));
			}
			String winner = context.above().get(path);
			if (winner != null && !PackIssueUtil.merged(path)) {
				issues.add(new PackIssue(PackIssue.HIDDEN, List.of(path, winner), file.width(), file.height(), file.size(), 0));
			}
			if (pack.found() != null) {
				if (PackIssueUtil.stitched(path) && !used.contains(path) && !pack.found().contains(path)) {
					long bytes = file.width() > 0 && file.height() > 0 ? (long) file.width() * file.height() * 4L : file.size();
					issues.add(new PackIssue(PackIssue.UNUSED, List.of(path), file.width(), file.height(), bytes, 0));
				}
				for (String ref : file.refs()) {
					if (!byPath.containsKey(ref) && !pack.found().contains(ref)) {
						missing.computeIfAbsent(ref, key -> new ArrayList<>()).add(path);
					}
				}
			}
		}
		for (Map.Entry<String, List<String>> entry : missing.entrySet()) {
			issues.add(new PackIssue(PackIssue.MISSING, List.of(entry.getKey(), entry.getValue().get(0)), 0, 0, 0, entry.getValue().size()));
		}
		for (PackFile entry : pack.loose()) {
			if (PackIssueUtil.junk(entry.path())) {
				issues.add(new PackIssue(PackIssue.JUNK, List.of(entry.path()), 0, 0, entry.size(), 0));
			} else if (!PackIssueUtil.validEntry(entry.path())) {
				issues.add(new PackIssue(PackIssue.INVALID_PATH, List.of(entry.path()), 0, 0, entry.size(), 0));
			}
		}
		PackIssueUtil.copies(issues, PackIssue.DUPLICATE, copies);
		PackIssueUtil.copies(issues, PackIssue.DUPLICATE_CONFIG, configs);
		return issues;
	}

	public static boolean stitched(String path) {
		String local = path.substring(path.indexOf(':') + 1);
		return (local.startsWith("textures/block/") || local.startsWith("textures/item/")) && local.endsWith(".png");
	}

	public static boolean merged(String path) {
		String local = path.substring(path.indexOf(':') + 1);
		return local.equals(PackRefUtil.SOUNDS) || local.endsWith(".json") && (local.startsWith("lang/") || local.startsWith("font/") || local.startsWith("atlases/"));
	}

	public static boolean junk(String entry) {
		String lower = entry.toLowerCase(Locale.ROOT);
		String[] parts = lower.split("/");
		for (int i = 0; i < parts.length - 1; i++) {
			if (JUNK_FOLDERS.contains(parts[i])) {
				return true;
			}
		}
		String name = parts[parts.length - 1];
		if (JUNK_NAMES.contains(name) || name.startsWith("._") || name.endsWith("~")) {
			return true;
		}
		int dot = name.lastIndexOf('.');
		return dot >= 0 && JUNK_EXTENSIONS.contains(name.substring(dot + 1));
	}

	public static boolean validEntry(String entry) {
		int start = entry.startsWith("assets/") ? 0 : entry.indexOf('/') + 1;
		if (!entry.startsWith("assets/", start)) {
			return true;
		}
		String rest = entry.substring(start + "assets/".length());
		int slash = rest.indexOf('/');
		if (slash < 0) {
			return true;
		}
		return PackRefUtil.validNamespace(rest.substring(0, slash)) && PackRefUtil.validPath(rest.substring(slash + 1));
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
		if (mcmeta == null || width <= 0 || height <= 0 || !TextureAnimationUtil.animated(mcmeta)) {
			return 0;
		}
		return TextureAnimationUtil.parse(mcmeta, width, height).sheetFrames();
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
				String path = PackRefUtil.resource(name, "sounds/", ".ogg");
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
