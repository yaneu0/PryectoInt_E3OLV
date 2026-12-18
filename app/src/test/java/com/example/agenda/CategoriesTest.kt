package com.example.agenda

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class CategoriesTest {
    private val thu = LocalDate.of(2026, 12, 17)

    private fun event(category: String?, id: Long = 1L, type: PlaceType = PlaceType.Event) = Event(
        id, "x", LatLng(1.0, 2.0), thu, LocalTime.of(9, 0), LocalTime.of(10, 0),
        Repeat.Daily, type, category,
    )

    // ---- the list of categories ----

    @Test fun eachCategoryAppearsOnceAlphabetically() {
        val events = listOf(event("friends"), event("Work"), event("friends"), event(null), event("  "))
        assertEquals(listOf("friends", "Work"), Categories.from(events))
    }

    @Test fun sameNameInDifferentCaseCountsOnce() =
        assertEquals(1, Categories.from(listOf(event("Friends"), event("friends"))).size)

    @Test fun noEventsMeansNoCategories() = assertEquals(emptyList<String>(), Categories.from(emptyList()))

    // ---- typing a new category ----

    @Test fun blankNameIsNotACategory() {
        assertNull(Categories.resolve(emptyList(), ""))
        assertNull(Categories.resolve(emptyList(), "   "))
    }

    @Test fun newNameIsCleaned() = assertEquals("Old friends", Categories.resolve(emptyList(), "  Old   friends "))

    @Test fun existingNameIsReusedIgnoringCase() =
        assertEquals("friends", Categories.resolve(listOf("friends", "Work"), "FRIENDS"))

    @Test fun longNamesAreCutToTheLimit() =
        assertEquals(Categories.MAX_LENGTH, Categories.resolve(emptyList(), "a".repeat(100))!!.length)

    @Test fun pickerOffersTheCategoryBeingCreated() {
        assertEquals(listOf("family", "friends"), Categories.options(listOf("friends"), "family"))
        assertEquals(listOf("friends"), Categories.options(listOf("friends"), "Friends"))
        assertEquals(listOf("friends"), Categories.options(listOf("friends"), null))
    }

    // ---- filtering the agenda ----

    @Test fun agendaCanBeFilteredByCategory() {
        val now = LocalDateTime.of(thu, LocalTime.of(8, 0))
        val events = listOf(event("friends", 1L), event("work", 2L), event(null, 3L))
        assertEquals(listOf(1L), Agenda.upcoming(events, now, "FRIENDS").map { it.first.id })
        assertEquals(listOf(1L, 2L, 3L), Agenda.upcoming(events, now).map { it.first.id }.sorted())
    }

    // ---- saved data ----

    @Test fun typeAndCategoryAreSaved() {
        val e = event("friends", 4L, PlaceType.Home)
        assertEquals(listOf(e), EventsJson.parse(EventsJson.toJson(listOf(e))))
    }

    @Test fun eventsSavedBeforeCategoriesExistedStillLoad() {
        val old = """[{"id":1,"title":"School","lat":1,"lon":2,"date":"2026-12-17","start":"09:00","end":"10:00","repeat":"Daily"}]"""
        val loaded = EventsJson.parse(old).single()
        assertEquals(PlaceType.Event, loaded.type)
        assertNull(loaded.category)
        assertEquals("School", loaded.title)
    }

    @Test fun unknownTypeFallsBackInsteadOfLosingTheEvent() {
        val json = """[{"id":1,"title":"A","lat":1,"lon":2,"date":"2026-12-17","start":"09:00","end":"10:00","repeat":"None","type":"Castle"}]"""
        assertEquals(PlaceType.Event, EventsJson.parse(json).single().type)
    }

    @Test fun blankCategoryLoadsAsNone() {
        val json = """[{"id":1,"title":"A","lat":1,"lon":2,"date":"2026-12-17","start":"09:00","end":"10:00","repeat":"None","category":"  "}]"""
        assertNull(EventsJson.parse(json).single().category)
    }
}
