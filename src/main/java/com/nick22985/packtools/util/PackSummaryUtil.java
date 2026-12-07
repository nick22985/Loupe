package com.nick22985.packtools.util;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.platform.PackContents;
import com.nick22985.lib.platform.PackFile;
import com.nick22985.lib.util.JsonUtil;
import com.nick22985.packtools.FontEntry;
import com.nick22985.packtools.PackContext;
import com.nick22985.packtools.PackIssue;
import com.nick22985.packtools.PackSummary;
import com.nick22985.packtools.TextureEntry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PackSummaryUtil {
	public static final int BIGGEST = 10;

	private PackSummaryUtil() {
	}

	public static List<PackSummary> summarize(List<PackContents> packs) {
		Set<String> refs = new HashSet<>();
		for (PackContents pack : packs) {
			for (PackFile file : pack.files()) {
				refs.addAll(file.refs());
			}
		}
		Map<String, String> above = new HashMap<>();
		List<PackSummary> out = new ArrayList<>();
		for (PackContents pack : packs) {
			out.add(PackSummaryUtil.summarize(pack, new PackContext(refs, above)));
			for (PackFile file : pack.files()) {
				above.putIfAbsent(file.path(), pack.title());
			}
		}
		return out;
	}

	public static PackSummary summarize(PackContents pack) {
		return PackSummaryUtil.summarize(pack, PackContext.EMPTY);
	}

	public static PackSummary summarize(PackContents pack, PackContext context) {
		long bytes = 0;
		int textures = 0;
		long pixels = 0;
		int models = 0;
		int items = 0;
		int blockstates = 0;
		int sounds = 0;
		long soundBytes = 0;
		List<FontEntry> fonts = new ArrayList<>();
		List<TextureEntry> images = new ArrayList<>();
		for (PackFile file : pack.files()) {
			bytes += file.size();
			String folder = PackSummaryUtil.folder(file.path());
			String path = file.path();
			if (folder.equals("textures") && path.endsWith(".png")) {
				textures++;
				if (file.width() > 0 && file.height() > 0) {
					pixels += (long) file.width() * file.height();
					images.add(new TextureEntry(path, file.width(), file.height(), file.size()));
				}
			} else if (folder.equals("models") && path.endsWith(".json")) {
				models++;
			} else if (folder.equals("items") && path.endsWith(".json")) {
				items++;
			} else if (folder.equals("blockstates") && path.endsWith(".json")) {
				blockstates++;
			} else if (folder.equals("sounds") && path.endsWith(".ogg")) {
				sounds++;
				soundBytes += file.size();
			} else if (folder.equals("font") && path.endsWith(".json")) {
				fonts.add(PackSummaryUtil.font(file));
			}
		}
		images.sort(Comparator.comparingLong(TextureEntry::pixels).reversed().thenComparing(TextureEntry::path));
		fonts.sort(Comparator.comparingInt(FontEntry::glyphs).reversed().thenComparing(FontEntry::path));
		List<TextureEntry> biggest = List.copyOf(images.subList(0, Math.min(BIGGEST, images.size())));
		List<PackIssue> issues = PackIssueUtil.find(pack, context);
		return new PackSummary(pack.id(), pack.title(), pack.source(), pack.error(), pack.files().size(), bytes, textures, pixels, models, items, blockstates, sounds,
			soundBytes, List.copyOf(fonts), biggest, PackIssueUtil.keep(issues), PackIssueUtil.totals(issues));
	}

	public static String folder(String path) {
		int colon = path.indexOf(':');
		int slash = path.indexOf('/', colon + 1);
		return slash < 0 ? path.substring(colon + 1) : path.substring(colon + 1, slash);
	}

	public static FontEntry font(PackFile file) {
		if (file.text() == null) {
			return new FontEntry(file.path(), 0, 0, List.of("?"));
		}
		Object root;
		try {
			root = JsonUtil.parse(file.text(), true);
		} catch (JsonException e) {
			return new FontEntry(file.path(), 0, 0, List.of("invalid"));
		}
		if (!(root instanceof Map<?, ?> map) || !(map.get("providers") instanceof List<?> providers)) {
			return new FontEntry(file.path(), 0, 0, List.of());
		}
		int glyphs = 0;
		Set<String> types = new LinkedHashSet<>();
		for (Object provider : providers) {
			if (!(provider instanceof Map<?, ?> entry)) {
				continue;
			}
			String type = String.valueOf(entry.get("type"));
			types.add(type);
			glyphs += PackSummaryUtil.glyphs(type, entry);
		}
		return new FontEntry(file.path(), providers.size(), glyphs, List.copyOf(types));
	}

	private static int glyphs(String type, Map<?, ?> provider) {
		if (type.equals("bitmap") && provider.get("chars") instanceof List<?> rows) {
			int total = 0;
			for (Object row : rows) {
				if (row instanceof String text) {
					total += (int) text.codePoints().filter(codePoint -> codePoint != 0 && codePoint != ' ').count();
				}
			}
			return total;
		}
		if (type.equals("space") && provider.get("advances") instanceof Map<?, ?> advances) {
			return advances.size();
		}
		return 0;
	}
}
