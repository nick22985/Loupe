package com.nick22985.lib.fabric.client;

import com.nick22985.lib.platform.AtlasInfo;
import com.nick22985.lib.platform.ReloadDiagnostics;
import com.nick22985.lib.platform.ReloadFreeze;
import com.nick22985.lib.platform.ReloadHotspot;
import com.nick22985.lib.platform.ReloadLog;
import com.nick22985.lib.platform.ReloadMessage;
import com.nick22985.lib.platform.ReloadPause;
import com.nick22985.lib.platform.ReloadReport;
import com.nick22985.lib.platform.ReloadStage;
import com.nick22985.lib.util.GcUtil;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.packs.resources.PreparableReloadListener;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public final class ReloadTracker {
	public static final int SAMPLE_MILLIS = 20;
	private static final long STALL_NANOS = 250_000_000L;
	private static final int FREEZE_LIMIT = 100;
	private static final int PAUSE_LIMIT = 100;
	private static final int MESSAGE_LIMIT = 200;
	private static final int MESSAGE_LENGTH = 600;
	private static final int HOTSPOT_LIMIT = 15;
	private static final int HOTSPOT_KEYS = 500;
	private static final int HOTSPOT_FRAMES = 3;
	private static final int STACK_FRAMES = 12;

	private final ReloadLog log;
	private final List<ReloadStage> stages = new ArrayList<>();
	private final List<AtlasInfo> atlases = new ArrayList<>();
	private List<String> packs = List.of();
	private String place;
	private int generation;
	private boolean active;
	private long startNanos;
	private long startMillis;
	private long heapBefore;
	private long heapPeak;
	private long gcCountBefore;
	private long gcMillisBefore;
	private long lastFrame;
	private int frames;
	private long longestFrame;
	private int stalls;
	private long stallNanos;
	private final List<ReloadFreeze> freezes = new ArrayList<>();
	private final List<ReloadPause> pauses = new ArrayList<>();
	private final Map<String, ReloadMessage> messages = new LinkedHashMap<>();
	private final Map<String, int[]> hotspotCounts = new LinkedHashMap<>();
	private final Map<String, List<String>> hotspotStacks = new LinkedHashMap<>();
	private boolean installed;
	private boolean enabled;
	private Thread capturing;

	public ReloadTracker(ReloadLog log) {
		this.log = log;
	}

	public synchronized boolean active() {
		return this.active;
	}

	public synchronized void enable() {
		this.enabled = true;
	}

	public synchronized int start(List<String> packs, String place) {
		if (!this.enabled) {
			return 0;
		}
		this.install();
		this.generation++;
		this.active = true;
		this.packs = List.copyOf(packs);
		this.place = place;
		this.stages.clear();
		this.atlases.clear();
		this.startNanos = System.nanoTime();
		this.startMillis = System.currentTimeMillis();
		this.heapBefore = this.heapUsed();
		this.heapPeak = this.heapBefore;
		this.gcCountBefore = this.gcCount();
		this.gcMillisBefore = this.gcMillis();
		this.lastFrame = this.startNanos;
		this.frames = 0;
		this.longestFrame = 0;
		this.stalls = 0;
		this.stallNanos = 0;
		this.freezes.clear();
		this.pauses.clear();
		this.messages.clear();
		this.hotspotCounts.clear();
		this.hotspotStacks.clear();
		this.capturing = Thread.currentThread();
		Thread sampler = new Thread(new ReloadSampler(this, this.generation, Thread.currentThread()), "Loupe reload sampler");
		sampler.setDaemon(true);
		sampler.start();
		return this.generation;
	}

	private void install() {
		if (this.installed) {
			return;
		}
		this.installed = true;
		try {
			new ReloadLogAppender(this).install();
		} catch (RuntimeException | LinkageError ignored) {
		}
		try {
			new ReloadGcListener(this).install();
		} catch (RuntimeException | LinkageError ignored) {
		}
	}

	public synchronized boolean running(int generation) {
		return this.active && this.generation == generation;
	}

	public synchronized boolean frozen(int generation) {
		return this.running(generation) && System.nanoTime() - this.lastFrame >= STALL_NANOS;
	}

	public synchronized void sample(int generation, StackTraceElement[] stack) {
		if (!this.running(generation) || stack.length == 0) {
			return;
		}
		List<String> frames = new ArrayList<>();
		List<String> key = new ArrayList<>();
		for (StackTraceElement element : stack) {
			String frame = element.getClassName() + "." + element.getMethodName();
			if (frames.size() < STACK_FRAMES) {
				frames.add(frame);
			}
			if (key.size() < HOTSPOT_FRAMES && !this.runtimeFrame(element.getClassName())) {
				key.add(frame);
			}
		}
		String id = String.join(" < ", key.isEmpty() ? frames.subList(0, 1) : key);
		int[] count = this.hotspotCounts.get(id);
		if (count == null) {
			if (this.hotspotCounts.size() >= HOTSPOT_KEYS) {
				return;
			}
			count = new int[1];
			this.hotspotCounts.put(id, count);
			this.hotspotStacks.put(id, List.copyOf(frames));
		}
		count[0]++;
	}

	private boolean runtimeFrame(String className) {
		return className.startsWith("java.") || className.startsWith("jdk.") || className.startsWith("sun.") || className.startsWith("com.sun.");
	}

	public synchronized void message(String level, String logger, String text) {
		if (!this.active) {
			return;
		}
		String trimmed = text.length() > MESSAGE_LENGTH ? text.substring(0, MESSAGE_LENGTH) + "..." : text;
		String key = level + " " + logger + " " + trimmed;
		ReloadMessage existing = this.messages.get(key);
		if (existing != null) {
			this.messages.put(key, new ReloadMessage(level, logger, trimmed, existing.count() + 1));
		} else if (this.messages.size() < MESSAGE_LIMIT) {
			this.messages.put(key, new ReloadMessage(level, logger, trimmed, 1));
		}
	}

	public synchronized void pause(long startedMillis, long millis, String collector, String cause) {
		if (this.active && startedMillis + millis >= this.startMillis && this.pauses.size() < PAUSE_LIMIT) {
			this.pauses.add(new ReloadPause(Math.max(0, startedMillis - this.startMillis), millis, collector, cause));
		}
	}

	public synchronized ReloadStageProbe probe(PreparableReloadListener listener) {
		if (!this.active || this.capturing != Thread.currentThread()) {
			return null;
		}
		return new ReloadStageProbe(this, this.generation, listener);
	}

	public void watch(int generation, CompletableFuture<?> done) {
		synchronized (this) {
			if (this.generation == generation) {
				this.capturing = null;
			}
		}
		if (generation == 0) {
			return;
		}
		done.whenComplete((result, error) -> this.finish(generation, error != null));
	}

	public synchronized void frame() {
		if (!this.active) {
			return;
		}
		this.frames++;
		this.measure();
	}

	private void measure() {
		long now = System.nanoTime();
		long gap = now - this.lastFrame;
		this.lastFrame = now;
		this.longestFrame = Math.max(this.longestFrame, gap);
		if (gap >= STALL_NANOS) {
			this.stalls++;
			this.stallNanos += gap;
			if (this.freezes.size() < FREEZE_LIMIT) {
				this.freezes.add(new ReloadFreeze((now - gap - this.startNanos) / 1_000_000L, gap));
			}
		}
		this.heapPeak = Math.max(this.heapPeak, this.heapUsed());
	}

	public synchronized void stage(int generation, String name, long prepareNanos, long applyNanos) {
		if (this.running(generation)) {
			this.stages.add(new ReloadStage(name, prepareNanos, applyNanos));
		}
	}

	public synchronized void atlas(AtlasInfo atlas) {
		if (this.active) {
			this.atlases.removeIf(existing -> existing.id().equals(atlas.id()));
			this.atlases.add(atlas);
		}
	}

	private void finish(int generation, boolean failed) {
		ReloadReport report;
		synchronized (this) {
			if (!this.active || generation != this.generation) {
				return;
			}
			this.measure();
			this.active = false;
			long heapAfter = this.heapUsed();
			List<ReloadStage> stages = new ArrayList<>(this.stages);
			stages.sort(Comparator.comparingLong(ReloadStage::nanos).reversed());
			List<AtlasInfo> atlases = new ArrayList<>(this.atlases);
			atlases.sort(Comparator.comparingLong(AtlasInfo::bytes).reversed());
			report = new ReloadReport(this.startMillis, System.nanoTime() - this.startNanos, failed, this.packs, List.copyOf(stages), List.copyOf(atlases),
				this.heapBefore, heapAfter, Math.max(this.heapPeak, heapAfter), Runtime.getRuntime().maxMemory(), this.gcCount() - this.gcCountBefore,
				this.gcMillis() - this.gcMillisBefore, this.frames, this.longestFrame, this.stalls, this.stallNanos, this.diagnostics(), this.place);
		}
		this.log.add(report);
	}

	private ReloadDiagnostics diagnostics() {
		List<ReloadHotspot> hotspots = new ArrayList<>();
		for (Map.Entry<String, int[]> entry : this.hotspotCounts.entrySet()) {
			hotspots.add(new ReloadHotspot(this.hotspotStacks.get(entry.getKey()), entry.getValue()[0]));
		}
		hotspots.sort(Comparator.comparingInt(ReloadHotspot::samples).reversed());
		List<ReloadMessage> messages = new ArrayList<>(this.messages.values());
		messages.sort(Comparator.comparing(ReloadMessage::error).reversed().thenComparing(Comparator.comparingInt(ReloadMessage::count).reversed()));
		return new ReloadDiagnostics(List.copyOf(this.freezes), List.copyOf(this.pauses), List.copyOf(hotspots.subList(0, Math.min(HOTSPOT_LIMIT, hotspots.size()))),
			List.copyOf(messages), SAMPLE_MILLIS);
	}

	private long heapUsed() {
		Runtime runtime = Runtime.getRuntime();
		return runtime.totalMemory() - runtime.freeMemory();
	}

	private long gcCount() {
		long total = 0;
		for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
			if (!GcUtil.concurrent(bean.getName())) {
				total += Math.max(0, bean.getCollectionCount());
			}
		}
		return total;
	}

	private long gcMillis() {
		long total = 0;
		for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
			if (!GcUtil.concurrent(bean.getName())) {
				total += Math.max(0, bean.getCollectionTime());
			}
		}
		return total;
	}
}
