package com.example.agenda

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class Repeat { None, Daily, Weekdays, Weekly }


enum class PlaceType { Home, Office, Other, Event }

data class Event(
    val id: Long,
    val title: String,
    val place: LatLng,

    val date: LocalDate,
    val start: LocalTime,
    val end: LocalTime,
    val repeat: Repeat,
    val type: PlaceType = PlaceType.Event,

    val category: String? = null,
) {
    fun occursOn(day: LocalDate): Boolean = when {
        day.isBefore(date) -> false
        else -> when (repeat) {
            Repeat.None -> day == date
            Repeat.Daily -> true
            Repeat.Weekdays -> day.dayOfWeek != DayOfWeek.SATURDAY && day.dayOfWeek != DayOfWeek.SUNDAY
            Repeat.Weekly -> day.dayOfWeek == date.dayOfWeek
        }
    }


    fun nextStart(now: LocalDateTime): LocalDateTime? {
        val today = now.toLocalDate()
        val first = if (today.isAfter(date)) today else date
        for (offset in 0..7) {
            val day = first.plusDays(offset.toLong())
            if (occursOn(day) && LocalDateTime.of(day, end).isAfter(now)) {
                return LocalDateTime.of(day, start)
            }
        }
        return null
    }
}

enum class EventError { TitleEmpty, TitleTooLong, EndNotAfterStart }

object EventRules {
    const val MAX_TITLE = 60

    fun errors(title: String, start: LocalTime, end: LocalTime): Set<EventError> {
        val result = mutableSetOf<EventError>()
        val cleaned = ProfileRules.clean(title)
        if (cleaned.isEmpty()) {
            result += EventError.TitleEmpty
        } else if (cleaned.length > MAX_TITLE) {
            result += EventError.TitleTooLong
        }
        if (!end.isAfter(start)) result += EventError.EndNotAfterStart
        return result
    }
}

object Agenda {

    fun upcoming(
        events: List<Event>,
        now: LocalDateTime,
        category: String? = null,
    ): List<Pair<Event, LocalDateTime>> =
        events
            .filter { category == null || it.category.equals(category, ignoreCase = true) }
            .mapNotNull { event -> event.nextStart(now)?.let { event to it } }
            .sortedBy { it.second }
}

object Categories {
    const val MAX_LENGTH = 30

    fun resolve(existing: List<String>, typed: String): String? {
        val cleaned = ProfileRules.clean(typed).take(MAX_LENGTH).trim()
        if (cleaned.isEmpty()) return null
        return existing.firstOrNull { it.equals(cleaned, ignoreCase = true) } ?: cleaned
    }

    fun from(events: List<Event>): List<String> =
        events
            .mapNotNull { it.category }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }

    fun options(saved: List<String>, current: String?): List<String> =
        if (current == null || saved.any { it.equals(current, ignoreCase = true) }) {
            saved
        } else {
            (saved + current).sortedBy { it.lowercase() }
        }
}

interface EventStore {
    fun load(): List<Event>
    fun save(events: List<Event>)
}

class EventBook(private val store: EventStore) {
    var events: List<Event> = store.load()
        private set

    fun add(event: Event): Event {
        val saved = event.copy(id = (events.maxOfOrNull { it.id } ?: 0L) + 1L)
        events = events + saved
        store.save(events)
        return saved
    }

    fun remove(id: Long) {
        events = events.filterNot { it.id == id }
        store.save(events)
    }
}
