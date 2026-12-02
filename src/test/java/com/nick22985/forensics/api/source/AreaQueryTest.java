package com.nick22985.forensics.api.source;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
class AreaQueryTest {
	private static final QueryTemplates LOGBLOCK = new QueryTemplates(Map.of(
		"area", "/lb area {radius} since {since}{player}{blocks} coords", "area_player", " player {player}", "area_blocks", " block {blocks}"), QueryTemplates.DEFAULT_TIME_FORMAT, " ");
	private static final QueryTemplates COREPROTECT = new QueryTemplates(Map.of(
		"area", "/co l r:{radius} t:{since}{player}{blocks}", "area_player", " u:{player}", "area_blocks", " b:{blocks}"), QueryTemplates.DEFAULT_TIME_FORMAT, ",");

	@Test
	void plainAreaLeavesOptionalPartsOut() {
		assertEquals("/lb area 20 since 4320m coords", LOGBLOCK.area(20, Duration.ofDays(3), null, List.of()));
		assertEquals("/co l r:20 t:4320m", COREPROTECT.area(20, Duration.ofDays(3), " ", null));
	}

	@Test
	void playerAndBlocksAreFilledIn() {
		assertEquals("/lb area 8 since 60m player Steve block diamond_ore stone coords", LOGBLOCK.area(8, Duration.ofHours(1), "Steve", List.of("minecraft:diamond_ore", "stone")));
		assertEquals("/co l r:8 t:1m u:Steve b:diamond_ore,stone", COREPROTECT.area(8, Duration.ofSeconds(5), "Steve", List.of("minecraft:diamond_ore", "stone")));
	}
}
