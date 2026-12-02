package com.nick22985.forensics.api;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public record Report(String name, String server, String dimension, ZoneId zone, Instant generated, List<Edit> edits, List<Deposit> deposits, List<Annotation> annotations, String screenshot) {
	public Report withScreenshot(String screenshot) {
		return new Report(this.name, this.server, this.dimension, this.zone, this.generated, this.edits, this.deposits, this.annotations, screenshot);
	}
}
