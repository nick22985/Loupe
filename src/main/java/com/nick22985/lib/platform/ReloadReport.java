package com.nick22985.lib.platform;

import java.util.List;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
public record ReloadReport(long started, long nanos, boolean failed, List<String> packs, List<ReloadStage> stages, List<AtlasInfo> atlases, long heapBefore, long heapAfter, long heapPeak, long heapMax, long gcCount, long gcMillis, int frames, long longestFrameNanos, int stalls, long stallNanos, ReloadDiagnostics diagnostics, String place) {
}
