package com.nick22985.packtools.util;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.platform.AtlasInfo;
import com.nick22985.lib.platform.ReloadDiagnostics;
import com.nick22985.lib.platform.ReloadFreeze;
import com.nick22985.lib.platform.ReloadHotspot;
import com.nick22985.lib.platform.ReloadMessage;
import com.nick22985.lib.platform.ReloadPause;
import com.nick22985.lib.platform.ReloadReport;
import com.nick22985.lib.platform.ReloadStage;
import com.nick22985.lib.util.JsonUtil;
import com.nick22985.packtools.FontEntry;
import com.nick22985.packtools.PackIssue;
import com.nick22985.packtools.PackIssueTotal;
import com.nick22985.packtools.PackSummary;
import com.nick22985.packtools.ReloadRecord;
import com.nick22985.packtools.TextureEntry;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class PackHistoryUtil {
	public static final String FORMAT = "loupe-reloads";
	public static final int VERSION = 2;

	private PackHistoryUtil() {
	}

	public static String write(List<ReloadRecord> records) {
		Map<String, Object> root = new LinkedHashMap<>();
		root.put("format", FORMAT);
		root.put("version", VERSION);
		List<Object> out = new ArrayList<>();
		for (ReloadRecord record : records) {
			out.add(PackHistoryUtil.record(record));
		}
		root.put("reloads", out);
		return JsonUtil.pretty(root);
	}

	private static Map<String, Object> record(ReloadRecord record) {
		ReloadReport report = record.report();
		Map<String, Object> out = new LinkedHashMap<>();
		out.put("started", report.started());
		out.put("nanos", report.nanos());
		out.put("failed", report.failed());
		out.put("packs", report.packs());
		if (report.place() != null) {
			out.put("place", report.place());
		}
		out.put("heap", List.of(report.heapBefore(), report.heapAfter(), report.heapPeak(), report.heapMax()));
		out.put("gc", List.of(report.gcCount(), report.gcMillis()));
		out.put("frames", List.of(report.frames(), report.longestFrameNanos(), report.stalls(), report.stallNanos()));
		List<Object> stages = new ArrayList<>();
		for (ReloadStage stage : report.stages()) {
			stages.add(List.of(stage.name(), stage.prepareNanos(), stage.applyNanos()));
		}
		out.put("stages", stages);
		List<Object> atlases = new ArrayList<>();
		for (AtlasInfo atlas : report.atlases()) {
			Map<String, Object> node = new LinkedHashMap<>();
			node.put("id", atlas.id());
			node.put("size", List.of(atlas.width(), atlas.height()));
			node.put("mip", List.of(atlas.mipLevel(), atlas.requestedMip()));
			node.put("sprites", atlas.sprites());
			node.put("limitingCount", atlas.limitingCount());
			node.put("limiting", atlas.limiting());
			atlases.add(node);
		}
		out.put("atlases", atlases);
		out.put("diagnostics", PackHistoryUtil.diagnostics(report.diagnostics()));
		if (record.scanned()) {
			List<Object> packs = new ArrayList<>();
			for (PackSummary pack : record.packs()) {
				packs.add(PackHistoryUtil.pack(pack));
			}
			out.put("contents", packs);
		}
		return out;
	}

	private static Map<String, Object> pack(PackSummary pack) {
		Map<String, Object> out = new LinkedHashMap<>();
		out.put("id", pack.id());
		out.put("title", pack.title());
		out.put("source", pack.source());
		if (pack.error() != null) {
			out.put("error", pack.error());
		}
		out.put("files", List.of(pack.files(), pack.bytes()));
		out.put("textures", List.of(pack.textures(), pack.pixels()));
		out.put("models", pack.models());
		out.put("items", pack.items());
		out.put("blockstates", pack.blockstates());
		out.put("sounds", List.of(pack.sounds(), pack.soundBytes()));
		List<Object> fonts = new ArrayList<>();
		for (FontEntry font : pack.fonts()) {
			fonts.add(List.of(font.path(), font.providers(), font.glyphs(), font.types()));
		}
		out.put("fonts", fonts);
		List<Object> biggest = new ArrayList<>();
		for (TextureEntry texture : pack.biggest()) {
			biggest.add(List.of(texture.path(), texture.width(), texture.height(), texture.size()));
		}
		out.put("biggest", biggest);
		List<Object> issues = new ArrayList<>();
		for (PackIssue issue : pack.issues()) {
			issues.add(List.of(issue.kind(), issue.paths(), issue.width(), issue.height(), issue.bytes(), issue.amount()));
		}
		out.put("issues", issues);
		List<Object> totals = new ArrayList<>();
		for (PackIssueTotal total : pack.totals()) {
			totals.add(List.of(total.kind(), total.count(), total.bytes()));
		}
		out.put("totals", totals);
		return out;
	}

	private static Map<String, Object> diagnostics(ReloadDiagnostics diagnostics) {
		Map<String, Object> out = new LinkedHashMap<>();
		out.put("sampleMillis", diagnostics.sampleMillis());
		List<Object> freezes = new ArrayList<>();
		for (ReloadFreeze freeze : diagnostics.freezes()) {
			freezes.add(List.of(freeze.offsetMillis(), freeze.nanos()));
		}
		out.put("freezes", freezes);
		List<Object> pauses = new ArrayList<>();
		for (ReloadPause pause : diagnostics.pauses()) {
			pauses.add(List.of(pause.offsetMillis(), pause.millis(), pause.collector(), pause.cause()));
		}
		out.put("pauses", pauses);
		List<Object> hotspots = new ArrayList<>();
		for (ReloadHotspot hotspot : diagnostics.hotspots()) {
			hotspots.add(List.of(hotspot.samples(), hotspot.frames()));
		}
		out.put("hotspots", hotspots);
		List<Object> messages = new ArrayList<>();
		for (ReloadMessage message : diagnostics.messages()) {
			messages.add(List.of(message.level(), message.logger(), message.text(), message.count()));
		}
		out.put("messages", messages);
		return out;
	}

	public static List<ReloadRecord> read(String json) throws JsonException {
		Object root = JsonUtil.parse(json.strip(), true);
		if (!(root instanceof Map<?, ?> map) || !(map.get("reloads") instanceof List<?> reloads)) {
			throw new JsonException("Not a reload history: expected an object with a \"reloads\" list", 0);
		}
		List<ReloadRecord> records = new ArrayList<>();
		for (Object item : reloads) {
			if (item instanceof Map<?, ?> node) {
				records.add(PackHistoryUtil.record(node));
			}
		}
		return records;
	}

	private static ReloadRecord record(Map<?, ?> node) {
		List<?> heap = PackHistoryUtil.list(node.get("heap"));
		List<?> gc = PackHistoryUtil.list(node.get("gc"));
		List<?> frames = PackHistoryUtil.list(node.get("frames"));
		List<ReloadStage> stages = new ArrayList<>();
		for (Object item : PackHistoryUtil.list(node.get("stages"))) {
			List<?> stage = PackHistoryUtil.list(item);
			stages.add(new ReloadStage(PackHistoryUtil.string(stage, 0), PackHistoryUtil.number(stage, 1), PackHistoryUtil.number(stage, 2)));
		}
		List<AtlasInfo> atlases = new ArrayList<>();
		for (Object item : PackHistoryUtil.list(node.get("atlases"))) {
			if (item instanceof Map<?, ?> atlas) {
				List<?> size = PackHistoryUtil.list(atlas.get("size"));
				List<?> mip = PackHistoryUtil.list(atlas.get("mip"));
				atlases.add(new AtlasInfo(String.valueOf(atlas.get("id")), (int) PackHistoryUtil.number(size, 0), (int) PackHistoryUtil.number(size, 1),
					(int) PackHistoryUtil.number(mip, 0), (int) PackHistoryUtil.number(mip, 1), (int) PackHistoryUtil.number(atlas.get("sprites")),
					(int) PackHistoryUtil.number(atlas.get("limitingCount")), PackHistoryUtil.strings(atlas.get("limiting"))));
			}
		}
		ReloadReport report = new ReloadReport(PackHistoryUtil.number(node.get("started")), PackHistoryUtil.number(node.get("nanos")), Boolean.TRUE.equals(node.get("failed")),
			PackHistoryUtil.strings(node.get("packs")), List.copyOf(stages), List.copyOf(atlases), PackHistoryUtil.number(heap, 0), PackHistoryUtil.number(heap, 1),
			PackHistoryUtil.number(heap, 2), PackHistoryUtil.number(heap, 3), PackHistoryUtil.number(gc, 0), PackHistoryUtil.number(gc, 1),
			(int) PackHistoryUtil.number(frames, 0), PackHistoryUtil.number(frames, 1), (int) PackHistoryUtil.number(frames, 2), PackHistoryUtil.number(frames, 3),
			PackHistoryUtil.diagnostics(node.get("diagnostics")), node.get("place") instanceof String place ? place : null);
		if (!(node.get("contents") instanceof List<?> contents)) {
			return new ReloadRecord(report, List.of(), false);
		}
		List<PackSummary> packs = new ArrayList<>();
		for (Object item : contents) {
			if (item instanceof Map<?, ?> pack) {
				packs.add(PackHistoryUtil.pack(pack));
			}
		}
		return new ReloadRecord(report, List.copyOf(packs), true);
	}

	private static PackSummary pack(Map<?, ?> node) {
		List<?> files = PackHistoryUtil.list(node.get("files"));
		List<?> textures = PackHistoryUtil.list(node.get("textures"));
		List<?> sounds = PackHistoryUtil.list(node.get("sounds"));
		List<FontEntry> fonts = new ArrayList<>();
		for (Object item : PackHistoryUtil.list(node.get("fonts"))) {
			List<?> font = PackHistoryUtil.list(item);
			fonts.add(new FontEntry(PackHistoryUtil.string(font, 0), (int) PackHistoryUtil.number(font, 1), (int) PackHistoryUtil.number(font, 2),
				PackHistoryUtil.strings(font.size() > 3 ? font.get(3) : null)));
		}
		List<TextureEntry> biggest = new ArrayList<>();
		for (Object item : PackHistoryUtil.list(node.get("biggest"))) {
			List<?> texture = PackHistoryUtil.list(item);
			biggest.add(new TextureEntry(PackHistoryUtil.string(texture, 0), (int) PackHistoryUtil.number(texture, 1), (int) PackHistoryUtil.number(texture, 2),
				PackHistoryUtil.number(texture, 3)));
		}
		List<PackIssue> issues = new ArrayList<>();
		for (Object item : PackHistoryUtil.list(node.get("issues"))) {
			List<?> issue = PackHistoryUtil.list(item);
			List<String> paths = PackHistoryUtil.strings(issue.size() > 1 ? issue.get(1) : null);
			if (!paths.isEmpty()) {
				issues.add(new PackIssue(PackHistoryUtil.string(issue, 0), paths, (int) PackHistoryUtil.number(issue, 2), (int) PackHistoryUtil.number(issue, 3),
					PackHistoryUtil.number(issue, 4), PackHistoryUtil.number(issue, 5)));
			}
		}
		List<PackIssueTotal> totals = new ArrayList<>();
		for (Object item : PackHistoryUtil.list(node.get("totals"))) {
			List<?> total = PackHistoryUtil.list(item);
			totals.add(new PackIssueTotal(PackHistoryUtil.string(total, 0), (int) PackHistoryUtil.number(total, 1), PackHistoryUtil.number(total, 2)));
		}
		Object error = node.get("error");
		return new PackSummary(String.valueOf(node.get("id")), String.valueOf(node.get("title")), String.valueOf(node.get("source")), error == null ? null : String.valueOf(error),
			(int) PackHistoryUtil.number(files, 0), PackHistoryUtil.number(files, 1), (int) PackHistoryUtil.number(textures, 0), PackHistoryUtil.number(textures, 1),
			(int) PackHistoryUtil.number(node.get("models")), (int) PackHistoryUtil.number(node.get("items")), (int) PackHistoryUtil.number(node.get("blockstates")),
			(int) PackHistoryUtil.number(sounds, 0), PackHistoryUtil.number(sounds, 1), List.copyOf(fonts), List.copyOf(biggest), List.copyOf(issues), List.copyOf(totals));
	}

	private static ReloadDiagnostics diagnostics(Object value) {
		if (!(value instanceof Map<?, ?> node)) {
			return ReloadDiagnostics.EMPTY;
		}
		List<ReloadFreeze> freezes = new ArrayList<>();
		for (Object item : PackHistoryUtil.list(node.get("freezes"))) {
			List<?> freeze = PackHistoryUtil.list(item);
			freezes.add(new ReloadFreeze(PackHistoryUtil.number(freeze, 0), PackHistoryUtil.number(freeze, 1)));
		}
		List<ReloadPause> pauses = new ArrayList<>();
		for (Object item : PackHistoryUtil.list(node.get("pauses"))) {
			List<?> pause = PackHistoryUtil.list(item);
			pauses.add(new ReloadPause(PackHistoryUtil.number(pause, 0), PackHistoryUtil.number(pause, 1), PackHistoryUtil.string(pause, 2), PackHistoryUtil.string(pause, 3)));
		}
		List<ReloadHotspot> hotspots = new ArrayList<>();
		for (Object item : PackHistoryUtil.list(node.get("hotspots"))) {
			List<?> hotspot = PackHistoryUtil.list(item);
			List<String> stack = PackHistoryUtil.strings(hotspot.size() > 1 ? hotspot.get(1) : null);
			if (!stack.isEmpty()) {
				hotspots.add(new ReloadHotspot(stack, (int) PackHistoryUtil.number(hotspot, 0)));
			}
		}
		List<ReloadMessage> messages = new ArrayList<>();
		for (Object item : PackHistoryUtil.list(node.get("messages"))) {
			List<?> message = PackHistoryUtil.list(item);
			messages.add(new ReloadMessage(PackHistoryUtil.string(message, 0), PackHistoryUtil.string(message, 1), PackHistoryUtil.string(message, 2),
				(int) PackHistoryUtil.number(message, 3)));
		}
		return new ReloadDiagnostics(List.copyOf(freezes), List.copyOf(pauses), List.copyOf(hotspots), List.copyOf(messages), (int) PackHistoryUtil.number(node.get("sampleMillis")));
	}

	private static List<?> list(Object value) {
		return value instanceof List<?> list ? list : List.of();
	}

	private static List<String> strings(Object value) {
		List<String> out = new ArrayList<>();
		for (Object item : PackHistoryUtil.list(value)) {
			out.add(String.valueOf(item));
		}
		return List.copyOf(out);
	}

	private static String string(List<?> list, int index) {
		return index < list.size() ? String.valueOf(list.get(index)) : "";
	}

	private static long number(List<?> list, int index) {
		return index < list.size() ? PackHistoryUtil.number(list.get(index)) : 0L;
	}

	private static long number(Object value) {
		return value instanceof Number number ? number.longValue() : 0L;
	}
}
