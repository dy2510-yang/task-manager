package com.example.taskmanager.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class RelativeDateParser {

	private static final Pattern ISO_DATE = Pattern.compile("\\b(\\d{4}-\\d{2}-\\d{2})\\b");

	private static final Pattern MONTH_OFFSET = Pattern.compile(
			"(?i)\\b(?:in\\s+)?(?:the\\s+)?next\\s+month\\b|\\b(?:in\\s+)a\\s+month\\b");

	private static final Pattern WEEK_OFFSET = Pattern.compile(
			"(?i)\\b(?:in\\s+)?(?:the\\s+)?next\\s+week\\b|\\b(?:in\\s+)(?:a|one)\\s+week\\b");

	private static final Pattern THANKSGIVING = Pattern.compile("(?i)\\bthanksgiving\\b");

	private static final Pattern CHRISTMAS = Pattern.compile("(?i)\\bchristmas\\b");

	private static final Pattern NEW_YEAR = Pattern.compile("(?i)\\bnew\\s+years?\\b");

	private static final Pattern INDEPENDENCE_DAY = Pattern.compile(
			"(?i)\\b(?:independence\\s+day|july\\s+4(?:th)?)\\b");

	private static final Pattern HALLOWEEN = Pattern.compile("(?i)\\bhalloween\\b");

	private static final Pattern TODAY_TOMORROW = Pattern.compile("\\b(?i)(today|tomorrow)\\b");

	private static final Pattern NEXT_DAY_OF_WEEK = Pattern.compile(
			"\\b(?i)next\\s+(monday|tuesday|wednesday|thursday|friday|saturday|sunday)\\b");

	private static final Pattern BY_OR_BEFORE_DAY = Pattern.compile(
			"\\b(?i)(?:by|before)\\s+(monday|tuesday|wednesday|thursday|friday|saturday|sunday)\\b");

	private static final Pattern DAY_OF_WEEK = Pattern.compile(
			"\\b(?i)(monday|tuesday|wednesday|thursday|friday|saturday|sunday)\\b");

	private static final Pattern VAGUE_FUTURE = Pattern.compile(
			"(?i)\\b(?:upcoming|later|soon|eventually|future)\\b");

	private static final Map<String, DayOfWeek> DAY_OF_WEEK_BY_NAME = Map.ofEntries(
			Map.entry("monday", DayOfWeek.MONDAY),
			Map.entry("tuesday", DayOfWeek.TUESDAY),
			Map.entry("wednesday", DayOfWeek.WEDNESDAY),
			Map.entry("thursday", DayOfWeek.THURSDAY),
			Map.entry("friday", DayOfWeek.FRIDAY),
			Map.entry("saturday", DayOfWeek.SATURDAY),
			Map.entry("sunday", DayOfWeek.SUNDAY));

	private RelativeDateParser() {
	}

	public static LocalDate parse(String text, LocalDate today) {
		Matcher isoMatcher = ISO_DATE.matcher(text);
		if (isoMatcher.find()) {
			LocalDate parsed = parseIsoDate(isoMatcher.group(1));
			if (parsed != null) {
				return parsed;
			}
		}

		if (MONTH_OFFSET.matcher(text).find()) {
			return today.plusMonths(1);
		}

		if (WEEK_OFFSET.matcher(text).find()) {
			return today.plusWeeks(1);
		}

		LocalDate holiday = parseHoliday(text, today);
		if (holiday != null) {
			return holiday;
		}

		Matcher todayTomorrowMatcher = TODAY_TOMORROW.matcher(text);
		if (todayTomorrowMatcher.find()) {
			return resolveTodayOrTomorrow(todayTomorrowMatcher.group(1), today);
		}

		Matcher nextDayMatcher = NEXT_DAY_OF_WEEK.matcher(text);
		if (nextDayMatcher.find()) {
			return nextOccurrenceOf(nextDayMatcher.group(1), today);
		}

		Matcher byBeforeMatcher = BY_OR_BEFORE_DAY.matcher(text);
		if (byBeforeMatcher.find()) {
			return upcomingWeekday(byBeforeMatcher.group(1), today);
		}

		Matcher dayMatcher = DAY_OF_WEEK.matcher(text);
		if (dayMatcher.find()) {
			return upcomingWeekday(dayMatcher.group(1), today);
		}

		if (VAGUE_FUTURE.matcher(text).find()) {
			return today.plusWeeks(1);
		}

		return today.plusDays(1);
	}

	private static LocalDate parseHoliday(String text, LocalDate today) {
		if (THANKSGIVING.matcher(text).find()) {
			return nextThanksgiving(today);
		}
		if (CHRISTMAS.matcher(text).find()) {
			return nextFixedHoliday(Month.DECEMBER, 25, today);
		}
		if (NEW_YEAR.matcher(text).find()) {
			return nextFixedHoliday(Month.JANUARY, 1, today);
		}
		if (INDEPENDENCE_DAY.matcher(text).find()) {
			return nextFixedHoliday(Month.JULY, 4, today);
		}
		if (HALLOWEEN.matcher(text).find()) {
			return nextFixedHoliday(Month.OCTOBER, 31, today);
		}
		return null;
	}

	private static LocalDate nextThanksgiving(LocalDate today) {
		LocalDate candidate = thanksgivingForYear(today.getYear());
		if (candidate.isBefore(today)) {
			candidate = thanksgivingForYear(today.getYear() + 1);
		}
		return candidate;
	}

	private static LocalDate thanksgivingForYear(int year) {
		return LocalDate.of(year, Month.NOVEMBER, 1)
				.with(TemporalAdjusters.dayOfWeekInMonth(4, DayOfWeek.THURSDAY));
	}

	private static LocalDate nextFixedHoliday(Month month, int dayOfMonth, LocalDate today) {
		LocalDate candidate = LocalDate.of(today.getYear(), month, dayOfMonth);
		if (candidate.isBefore(today)) {
			candidate = LocalDate.of(today.getYear() + 1, month, dayOfMonth);
		}
		return candidate;
	}

	private static LocalDate parseIsoDate(String value) {
		try {
			return LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE);
		}
		catch (DateTimeParseException ex) {
			return null;
		}
	}

	private static LocalDate resolveTodayOrTomorrow(String keyword, LocalDate today) {
		if ("today".equalsIgnoreCase(keyword)) {
			return today;
		}
		return today.plusDays(1);
	}

	private static LocalDate nextOccurrenceOf(String dayName, LocalDate today) {
		DayOfWeek targetDay = DAY_OF_WEEK_BY_NAME.get(dayName.toLowerCase(Locale.ROOT));
		return today.with(TemporalAdjusters.next(targetDay));
	}

	private static LocalDate upcomingWeekday(String dayName, LocalDate today) {
		DayOfWeek targetDay = DAY_OF_WEEK_BY_NAME.get(dayName.toLowerCase(Locale.ROOT));
		if (today.getDayOfWeek() == targetDay) {
			return today.plusWeeks(1);
		}
		return today.with(TemporalAdjusters.next(targetDay));
	}

}
