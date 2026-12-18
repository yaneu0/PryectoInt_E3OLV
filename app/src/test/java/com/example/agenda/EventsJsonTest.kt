package com.example.agenda

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class EventsJsonTest {
    private val sample = Event(
        id = 3L, title = "School (\"main\" campus) ñ", place = LatLng(19.1738, -96.1342),
        date = LocalDate.of(2026, 12, 17), start = LocalTime.of(8, 30), end = LocalTime.of(14, 15),
        repeat = Repeat.Weekdays,
    )

    @Test fun roundTripKeepsEverything() =
        assertEquals(listOf(sample), EventsJson.parse(EventsJson.toJson(listOf(sample))))

    @Test fun emptyListRoundTrips() =
        assertEquals(emptyList<Event>(), EventsJson.parse(EventsJson.toJson(emptyList())))

    @Test fun corruptTextGivesNoEvents() {
        assertEquals(emptyList<Event>(), EventsJson.parse("not json"))
        assertEquals(emptyList<Event>(), EventsJson.parse(""))
    }

    @Test fun oneBadEntryDoesNotLoseTheGoodOnes() {
        val good = EventsJson.toJson(listOf(sample)).removePrefix("[").removeSuffix("]")
        val bad = """{"id":9,"title":"x","lat":1,"lon":2,"date":"nope","start":"09:00","end":"10:00","repeat":"None"}"""
        assertEquals(listOf(sample), EventsJson.parse("[$bad,$good]"))
    }

    @Test fun unknownRepeatValueSkipsThatEntry() {
        val unknown = """{"id":9,"title":"x","lat":1,"lon":2,"date":"2026-12-17","start":"09:00","end":"10:00","repeat":"Yearly"}"""
        assertEquals(emptyList<Event>(), EventsJson.parse("[$unknown]"))
    }
}
