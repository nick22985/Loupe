package com.nick22985.lib.platform;

import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record ReloadDiagnostics(List<ReloadFreeze> freezes, List<ReloadPause> pauses, List<ReloadHotspot> hotspots, List<ReloadMessage> messages, int sampleMillis) {
	public static final ReloadDiagnostics EMPTY = new ReloadDiagnostics(List.of(), List.of(), List.of(), List.of(), 0);

	public int messageCount() {
		int total = 0;
		for (ReloadMessage message : this.messages) {
			total += message.count();
		}
		return total;
	}

	public int hotspotSamples() {
		int total = 0;
		for (ReloadHotspot hotspot : this.hotspots) {
			total += hotspot.samples();
		}
		return total;
	}
}
