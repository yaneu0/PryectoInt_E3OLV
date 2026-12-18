package com.example.agenda

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class EventTest {
    private val thu = LocalDate.of(2026, 12, 17)

    private fun event(
        date: LocalDate = thu,
        repeat: Repeat = Repeat.None,
        start: LocalTime = LocalTime.of(9, 0),
        end: LocalTime = LocalTime.of(10, 0),
        id: Long = 1L,
    ) = Event(id, "School", LatLng(1.0, 2.0), date, start, end, repeat)

    private fun at(day: LocalDate, hour: Int, minute: Int = 0) =
        LocalDateTime.of(day, LocalTime.of(hour, minute))

    // ---- which days an event happens on ----

    @Test fun oneOffHappensOnlyOnItsDate() {
        val e = event()
        assertTrue(e.occursOn(thu))
        assertFalse(e.occursOn(thu.plusDays(1)))
        assertFalse(e.occursOn(thu.minusDays(1)))
    }

    @Test fun dailyStartsOnItsDateNotBefore() {
        val e = event(repeat = Repeat.Daily)
        assertFalse(e.occursOn(thu.minusDays(1)))
        assertTrue(e.occursOn(thu))
        assertTrue(e.occursOn(thu.plusDays(100)))
    }

    @Test fun weekdaysSkipTheWeekend() {
        val e = event(repeat = Repeat.Weekdays)
        assertTrue(e.occursOn(thu.plusDays(1)))   // Friday
        assertFalse(e.occursOn(thu.plusDays(2)))  // Saturday
        assertFalse(e.occursOn(thu.plusDays(3)))  // Sunday
        assertTrue(e.occursOn(thu.plusDays(4)))   // Monday
    }

    @Test fun weeklyRepeatsOnTheSameWeekday() {
        val e = event(repeat = Repeat.Weekly)
        assertTrue(e.occursOn(thu.plusDays(7)))
        assertTrue(e.occursOn(thu.plusDays(14)))
        assertFalse(e.occursOn(thu.plusDays(3)))
    }

    // ---- the next time it happens ----

    @Test fun upcomingOneOffGivesItsStart() =
        assertEquals(at(thu, 9), event().nextStart(at(thu, 8)))

    @Test fun somethingHappeningRightNowStillCounts() =
        assertEquals(at(thu, 9), event().nextStart(at(thu, 9, 30)))

    @Test fun finishedOneOffHasNoNext() = assertNull(event().nextStart(at(thu, 10)))

    @Test fun dailyRollsOverToTomorrowAfterItEnds() =
        assertEquals(at(thu.plusDays(1), 9), event(repeat = Repeat.Daily).nextStart(at(thu, 11)))

    @Test fun weekdaysSkipFromFridayToMonday() =
        assertEquals(
            at(thu.plusDays(4), 9),
            event(repeat = Repeat.Weekdays).nextStart(at(thu.plusDays(1), 11)),
        )

    @Test fun weeklyRollsToNextWeek() =
        assertEquals(at(thu.plusDays(7), 9), event(repeat = Repeat.Weekly).nextStart(at(thu, 11)))

    @Test fun repeatingEventWaitsForItsFirstDate() =
        assertEquals(
            at(thu.plusDays(30), 9),
            event(date = thu.plusDays(30), repeat = Repeat.Daily).nextStart(at(thu, 8)),
        )

    @Test fun pastOneOffOnAnEarlierDayHasNoNext() =
        assertNull(event(date = thu.minusDays(3)).nextStart(at(thu, 8)))

    // ---- agenda ordering ----

    @Test fun agendaIsSoonestFirstAndDropsPastEvents() {
        val past = event(date = thu.minusDays(1), id = 1L)
        val later = event(start = LocalTime.of(15, 0), end = LocalTime.of(16, 0), id = 2L)
        val sooner = event(id = 3L)
        val result = Agenda.upcoming(listOf(past, later, sooner), at(thu, 8))
        assertEquals(listOf(3L, 2L), result.map { it.first.id })
    }

    // ---- form rules ----

    private val nine = LocalTime.of(9, 0)
    private val ten = LocalTime.of(10, 0)

    @Test fun validFormHasNoErrors() = assertEquals(emptySet<EventError>(), EventRules.errors("School", nine, ten))

    @Test fun blankTitleIsRejected() {
        assertEquals(setOf(EventError.TitleEmpty), EventRules.errors("", nine, ten))
        assertEquals(setOf(EventError.TitleEmpty), EventRules.errors("   ", nine, ten))
    }

    @Test fun titleLengthLimit() {
        assertEquals(emptySet<EventError>(), EventRules.errors("a".repeat(EventRules.MAX_TITLE), nine, ten))
        assertEquals(setOf(EventError.TitleTooLong), EventRules.errors("a".repeat(EventRules.MAX_TITLE + 1), nine, ten))
    }

    @Test fun endMustBeAfterStart() {
        assertEquals(setOf(EventError.EndNotAfterStart), EventRules.errors("School", ten, nine))
        assertEquals(setOf(EventError.EndNotAfterStart), EventRules.errors("School", nine, nine))
    }

    @Test fun errorsAreReportedTogether() =
        assertEquals(setOf(EventError.TitleEmpty, EventError.EndNotAfterStart), EventRules.errors("", ten, nine))
}
