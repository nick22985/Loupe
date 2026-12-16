package com.nick22985.forensics.api;

import com.nick22985.forensics.api.source.DateFormat;
import com.nick22985.forensics.api.source.ParsedTime;
import com.nick22985.forensics.api.util.TimeUtil;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TimeUtilTest {
	private static final List<DateFormat> FORMATS = List.of(DateFormat.of("yy-MM-dd HH:mm:ss"), DateFormat.of("MM-dd HH:mm:ss"), DateFormat.of("MM-dd HH:mm"));

	@Test
	void relativeToleranceGrowsWithAge() {
		Instant now = Instant.parse("2026-06-01T12:00:00Z");
		assertEquals(Duration.ofMinutes(1), TimeUtil.relativeTolerance(now.minusSeconds(600), now));
		assertEquals(Duration.ofMinutes(144), TimeUtil.relativeTolerance(now.minus(Duration.ofDays(2)), now));
	}

	@Test
	void readsDatesWithAndWithoutYear() {
		Instant now = Instant.parse("2026-06-01T12:00:00Z");
		ParsedTime full = TimeUtil.absolute("25-03-04 05:06:07", FORMATS, ZoneOffset.UTC, now);
		assertEquals(Instant.parse("2025-03-04T05:06:07Z"), full.instant());
		assertEquals(TimePrecision.EXACT, full.precision());
		assertEquals(Instant.parse("2026-03-04T05:06:07Z"), TimeUtil.absolute("03-04 05:06:07", FORMATS, ZoneOffset.UTC, now).instant());
		ParsedTime minute = TimeUtil.absolute("03-04 05:06", FORMATS, ZoneOffset.UTC, now);
		assertEquals(TimePrecision.MINUTE, minute.precision());
		assertNull(TimeUtil.absolute("yesterday", FORMATS, ZoneOffset.UTC, now));
	}

	@Test
	void yearlessDatesAcrossNewYearGoBack() {
		Instant now = Instant.parse("2027-01-01T00:10:00Z");
		assertEquals(Instant.parse("2026-12-31T23:59:00Z"), TimeUtil.absolute("12-31 23:59:00", FORMATS, ZoneOffset.UTC, now).instant());
		assertEquals(Instant.parse("2027-01-01T00:05:00Z"), TimeUtil.absolute("01-01 00:05:00", FORMATS, ZoneOffset.UTC, now).instant());
	}

	@Test
	void appliesZonesAndDaylightSaving() {
		ZoneId london = ZoneId.of("Europe/London");
		Instant now = Instant.parse("2026-08-01T00:00:00Z");
		assertEquals(Instant.parse("2026-07-01T11:00:00Z"), TimeUtil.absolute("07-01 12:00:00", FORMATS, london, now).instant());
		assertEquals(Instant.parse("2026-01-10T12:00:00Z"), TimeUtil.absolute("01-10 12:00:00", FORMATS, london, now).instant());
	}

	@Test
	void readsRelativeAges() {
		Instant now = Instant.parse("2026-06-01T12:00:00Z");
		assertEquals(now.minusSeconds(1512), TimeUtil.relative("0.42", "h", now));
		assertEquals(now.minus(Duration.ofMinutes(4464)), TimeUtil.relative("3,10", "d", now));
		assertNull(TimeUtil.relative("1", "q", now));
		assertEquals(Duration.ofDays(30), TimeUtil.duration("30d"));
		assertEquals(Instant.parse("2026-06-01T11:30:00Z"), TimeUtil.point("30m", now, ZoneOffset.UTC));
		assertEquals(Instant.parse("2026-12-01T14:00:00Z"), TimeUtil.point("2026-12-01 14:00", now, ZoneOffset.UTC));
	}

	@Test
	void estimatesServerOffsets() {
		Instant now = Instant.parse("2026-06-01T12:00:00Z");
		assertEquals(ZoneOffset.ofHours(10), TimeUtil.estimateOffset(LocalDateTime.parse("2026-06-01T22:03:00"), now));
		assertEquals(ZoneOffset.ofHoursMinutes(-3, -30), TimeUtil.estimateOffset(LocalDateTime.parse("2026-06-01T08:29:00"), now));
		assertNull(TimeUtil.estimateOffset(LocalDateTime.parse("2026-06-03T08:29:00"), now));
		assertEquals("UTC", TimeUtil.utc(ZoneOffset.UTC));
		assertEquals("UTC+10:00", TimeUtil.utc(ZoneOffset.ofHours(10)));
	}
}
