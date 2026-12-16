package com.nick22985.forensics.api.util;

import com.nick22985.forensics.api.TimePrecision;
import com.nick22985.forensics.api.source.DateFormat;
import com.nick22985.forensics.api.source.ParsedTime;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalQueries;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class TimeUtil {
	private static final Duration MIN_SLACK = Duration.ofMinutes(1);
	private static final Pattern DURATION = Pattern.compile("^(\\d+(?:[.,]\\d+)?)\\s*([smhdwy]|mo)$");
	private static final DateTimeFormatter WINDOW = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ROOT);
	private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("MM-dd HH:mm", Locale.ROOT);
	private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ROOT);
	private static final long OFFSET_STEP = 900;
	private static final long OFFSET_LIMIT = 14 * 3600;
	private static final Duration RELATIVE_SLACK = Duration.ofMinutes(1);
	private static final int RELATIVE_SHARE = 20;

	private TimeUtil() {
	}

	public static ParsedTime absolute(String text, List<DateFormat> formats, ZoneId zone, Instant now) {
		String trimmed = text.trim();
		for (DateFormat format : formats) {
			TemporalAccessor parsed;
			try {
				parsed = format.formatter().parse(trimmed);
			} catch (DateTimeParseException e) {
				continue;
			}
			LocalDateTime local = local(parsed, format, zone, now);
			if (local != null) {
				return new ParsedTime(local.atZone(zone).toInstant(), format.seconds() ? TimePrecision.EXACT : TimePrecision.MINUTE);
			}
		}
		return null;
	}

	public static Instant relative(String age, String unit, Instant received) {
		if (age == null || unit == null) {
			return null;
		}
		Duration duration = duration(age, unit);
		return duration == null ? null : received.minus(duration);
	}

	public static Duration relativeTolerance(Instant time, Instant now) {
		Duration share = Duration.between(time, now).abs().dividedBy(RELATIVE_SHARE);
		return share.compareTo(RELATIVE_SLACK) > 0 ? share : RELATIVE_SLACK;
	}

	public static Duration duration(String spec) {
		if (spec == null) {
			return null;
		}
		Matcher matcher = DURATION.matcher(spec.trim().toLowerCase(Locale.ROOT));
		return matcher.matches() ? duration(matcher.group(1), matcher.group(2)) : null;
	}

	public static Duration duration(String age, String unit) {
		double amount;
		try {
			amount = Double.parseDouble(age.trim().replace(',', '.'));
		} catch (NumberFormatException e) {
			return null;
		}
		long seconds = switch (unit.trim().toLowerCase(Locale.ROOT)) {
			case "s" -> 1;
			case "m" -> 60;
			case "h" -> 3600;
			case "d" -> 86400;
			case "w" -> 604800;
			case "mo" -> 2592000;
			case "y" -> 31536000;
			default -> -1;
		};
		return seconds < 0 ? null : Duration.ofMillis(Math.round(amount * seconds * 1000));
	}

	public static Instant point(String spec, Instant now, ZoneId zone) {
		if (spec == null || spec.isBlank()) {
			return null;
		}
		Duration ago = duration(spec);
		if (ago != null) {
			return now.minus(ago);
		}
		try {
			return LocalDateTime.parse(spec.trim(), WINDOW).atZone(zone).toInstant();
		} catch (DateTimeParseException e) {
			return null;
		}
	}

	public static ZoneOffset estimateOffset(LocalDateTime serverWall, Instant now) {
		long difference = serverWall.toEpochSecond(ZoneOffset.UTC) - now.getEpochSecond();
		long rounded = Math.round(difference / (double) OFFSET_STEP) * OFFSET_STEP;
		if (Math.abs(rounded) > OFFSET_LIMIT) {
			return null;
		}
		return ZoneOffset.ofTotalSeconds((int) rounded);
	}

	public static String utc(ZoneOffset offset) {
		return offset.getTotalSeconds() == 0 ? "UTC" : "UTC" + offset.getId();
	}

	public static ZoneId zone(String name) {
		if (name == null || name.isBlank() || name.equalsIgnoreCase("auto")) {
			return null;
		}
		try {
			return ZoneId.of(name.trim());
		} catch (DateTimeException e) {
			return null;
		}
	}

	public static String shortTime(Instant time, ZoneId zone) {
		return SHORT.format(time.atZone(zone));
	}

	public static String fullTime(Instant time, ZoneId zone) {
		return FULL.format(time.atZone(zone));
	}

	public static String clock(Instant time, ZoneId zone) {
		ZonedDateTime at = time.atZone(zone);
		return String.format(Locale.ROOT, "%02d:%02d", at.getHour(), at.getMinute());
	}

	public static String ago(Instant time, Instant now) {
		long seconds = Math.max(0, Duration.between(time, now).getSeconds());
		if (seconds < 60) {
			return seconds + "s";
		}
		if (seconds < 3600) {
			return seconds / 60 + "m";
		}
		if (seconds < 86400) {
			return seconds / 3600 + "h";
		}
		return seconds / 86400 + "d";
	}

	private static LocalDateTime local(TemporalAccessor parsed, DateFormat format, ZoneId zone, Instant now) {
		LocalTime time = parsed.query(TemporalQueries.localTime());
		if (time == null) {
			return null;
		}
		LocalDate date = parsed.query(TemporalQueries.localDate());
		if (date != null) {
			return LocalDateTime.of(date, time);
		}
		if (format.year() || !parsed.isSupported(ChronoField.MONTH_OF_YEAR) || !parsed.isSupported(ChronoField.DAY_OF_MONTH)) {
			return null;
		}
		int month = (int) parsed.getLong(ChronoField.MONTH_OF_YEAR);
		int day = (int) parsed.getLong(ChronoField.DAY_OF_MONTH);
		LocalDateTime current = now.atZone(zone).toLocalDateTime();
		LocalDateTime guess = dated(current.getYear(), month, day, time);
		if (guess == null || guess.isAfter(current.plusDays(1))) {
			guess = dated(current.getYear() - 1, month, day, time);
		}
		return guess;
	}

	private static LocalDateTime dated(int year, int month, int day, LocalTime time) {
		try {
			return LocalDateTime.of(LocalDate.of(year, month, day), time);
		} catch (DateTimeException e) {
			return null;
		}
	}

	public static Duration slack(Instant time, Instant now) {
		Duration scaled = Duration.between(time, now).dividedBy(100);
		return scaled.compareTo(MIN_SLACK) > 0 ? scaled : MIN_SLACK;
	}
}
