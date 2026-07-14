package com.example.taskmanager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class RelativeDateParserTest {

	private static final LocalDate TODAY = LocalDate.of(2026, 5, 28);

	@ParameterizedTest
	@MethodSource("monthPhrases")
	void parsesMonthOffsets(String text, LocalDate expected) {
		assertEquals(expected, RelativeDateParser.parse(text, TODAY));
	}

	static Stream<Arguments> monthPhrases() {
		LocalDate oneMonthLater = TODAY.plusMonths(1);
		return Stream.of(
				Arguments.of("Surgery in next month", oneMonthLater),
				Arguments.of("Surgery in the next month", oneMonthLater),
				Arguments.of("Schedule checkup next month", oneMonthLater),
				Arguments.of("Follow up in a month", oneMonthLater));
	}

	@ParameterizedTest
	@MethodSource("weekPhrases")
	void parsesWeekOffsets(String text, LocalDate expected) {
		assertEquals(expected, RelativeDateParser.parse(text, TODAY));
	}

	static Stream<Arguments> weekPhrases() {
		LocalDate oneWeekLater = TODAY.plusWeeks(1);
		return Stream.of(
				Arguments.of("Team sync next week", oneWeekLater),
				Arguments.of("Review in next week", oneWeekLater),
				Arguments.of("Vacation in a week", oneWeekLater),
				Arguments.of("Deadline in one week", oneWeekLater));
	}

	@Test
	void parsesTodayAndTomorrow() {
		assertEquals(TODAY, RelativeDateParser.parse("Submit form today", TODAY));
		assertEquals(TODAY.plusDays(1), RelativeDateParser.parse("Call clinic tomorrow", TODAY));
	}

	@Test
	void parsesIsoDate() {
		assertEquals(LocalDate.of(2026, 6, 15), RelativeDateParser.parse("Pay invoice by 2026-06-15", TODAY));
	}

	@Test
	void parsesNextWeekday() {
		assertEquals(LocalDate.of(2026, 5, 29), RelativeDateParser.parse("Meet next Friday", TODAY));
	}

	@Test
	void parsesByOrBeforeWeekday() {
		assertEquals(LocalDate.of(2026, 5, 29), RelativeDateParser.parse("Submit before Friday", TODAY));
		assertEquals(LocalDate.of(2026, 5, 29), RelativeDateParser.parse("Finish by Friday", TODAY));
	}

	@Test
	void parsesStandaloneWeekdayAsUpcomingOccurrence() {
		assertEquals(LocalDate.of(2026, 5, 29), RelativeDateParser.parse("Dentist on Friday", TODAY));
	}

	@Test
	void usesFollowingWeekWhenTodayMatchesWeekday() {
		LocalDate friday = LocalDate.of(2026, 5, 29);
		assertEquals(LocalDate.of(2026, 6, 5), RelativeDateParser.parse("Submit by Friday", friday));
		assertEquals(LocalDate.of(2026, 6, 5), RelativeDateParser.parse("Meeting on Friday", friday));
	}

	@ParameterizedTest
	@MethodSource("commonFallbackPhrases")
	void parsesCommonFallbackPhrases(String text, LocalDate expected) {
		assertEquals(expected, RelativeDateParser.parse(text, TODAY));
	}

	static Stream<Arguments> commonFallbackPhrases() {
		return Stream.of(
				Arguments.of("Submit form today", TODAY),
				Arguments.of("Call clinic tomorrow", TODAY.plusDays(1)),
				Arguments.of("Team sync next week", TODAY.plusWeeks(1)),
				Arguments.of("Surgery in next month", TODAY.plusMonths(1)),
				Arguments.of("Thanksgiving party", LocalDate.of(2026, 11, 26)),
				Arguments.of("Christmas party", LocalDate.of(2026, 12, 25)));
	}

	@Test
	void parsesUsHolidays() {
		assertEquals(LocalDate.of(2026, 11, 26), RelativeDateParser.parse("Thanksgiving party", TODAY));
		assertEquals(LocalDate.of(2026, 12, 25), RelativeDateParser.parse("Christmas shopping", TODAY));
		assertEquals(LocalDate.of(2026, 12, 25), RelativeDateParser.parse("Christmas party", TODAY));
		assertEquals(LocalDate.of(2027, 1, 1), RelativeDateParser.parse("New Year celebration", TODAY));
		assertEquals(LocalDate.of(2026, 7, 4), RelativeDateParser.parse("Independence Day BBQ", TODAY));
		assertEquals(LocalDate.of(2026, 10, 31), RelativeDateParser.parse("Halloween costume", TODAY));
		assertEquals(LocalDate.of(2026, 7, 4), RelativeDateParser.parse("Party on July 4", TODAY));
	}

	@Test
	void rollsHolidaysForwardAfterTheyPass() {
		LocalDate afterThanksgiving = LocalDate.of(2026, 11, 27);
		assertEquals(LocalDate.of(2027, 11, 25), RelativeDateParser.parse("Thanksgiving dinner", afterThanksgiving));

		LocalDate afterChristmas = LocalDate.of(2026, 12, 26);
		assertEquals(LocalDate.of(2027, 12, 25), RelativeDateParser.parse("Christmas gifts", afterChristmas));
	}

	@Test
	void usesReasonableFutureDateForVagueFutureLanguage() {
		assertEquals(TODAY.plusWeeks(1), RelativeDateParser.parse("Something upcoming", TODAY));
	}

	@Test
	void defaultsToTomorrowWhenNoTemporalHint() {
		assertEquals(TODAY.plusDays(1), RelativeDateParser.parse("Buy milk", TODAY));
	}

}
