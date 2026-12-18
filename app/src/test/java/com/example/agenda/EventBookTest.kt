package com.example.agenda

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class EventBookTest {
    private class FakeStore(var saved: List<Event> = emptyList()) : EventStore {
        var saveCount = 0
        override fun load() = saved
        override fun save(events: List<Event>) {
            saved = events
            saveCount++
        }
    }

    private fun event(title: String = "School", id: Long = 0L) = Event(
        id, title, LatLng(1.0, 2.0), LocalDate.of(2026, 12, 17),
        LocalTime.of(9, 0), LocalTime.of(10, 0), Repeat.Daily,
    )

    @Test fun startsEmpty() = assertEquals(emptyList<Event>(), EventBook(FakeStore()).events)

    @Test fun addAssignsIncreasingIdsAndSaves() {
        val store = FakeStore()
        val book = EventBook(store)
        assertEquals(1L, book.add(event("A")).id)
        assertEquals(2L, book.add(event("B")).id)
        assertEquals(listOf("A", "B"), store.saved.map { it.title })
        assertEquals(2, store.saveCount)
    }

    @Test fun loadsWhatWasSavedBefore() {
        val book = EventBook(FakeStore(listOf(event("Old", id = 7L))))
        assertEquals(8L, book.add(event("New")).id)
        assertEquals(listOf("Old", "New"), book.events.map { it.title })
    }

    @Test fun removeDeletesAndSaves() {
        val store = FakeStore()
        val book = EventBook(store)
        val first = book.add(event("A"))
        book.add(event("B"))
        book.remove(first.id)
        assertEquals(listOf("B"), store.saved.map { it.title })
    }

    @Test fun idsAreNotReusedAfterRemoval() {
        val book = EventBook(FakeStore())
        book.add(event("A"))
        val second = book.add(event("B"))
        book.remove(second.id)
        assertEquals(2L, book.add(event("C")).id)
    }
}
