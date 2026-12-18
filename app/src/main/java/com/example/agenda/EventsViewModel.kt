package com.example.agenda

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class EventsViewModel(store: EventStore) : ViewModel() {
    private val book = EventBook(store)

    var events: List<Event> by mutableStateOf(book.events)
        private set

    fun add(event: Event) {
        book.add(event)
        events = book.events
    }

    fun remove(id: Long) {
        book.remove(id)
        events = book.events
    }
}

class EventsViewModelFactory(private val store: EventStore) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = EventsViewModel(store) as T
}
