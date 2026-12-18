package com.example.agenda

import android.content.Context

class SharedPrefsEventStore(context: Context) : EventStore {
    private val prefs = context.applicationContext
        .getSharedPreferences("events", Context.MODE_PRIVATE)

    override fun load(): List<Event> = EventsJson.parse(prefs.getString(KEY, null) ?: "[]")

    override fun save(events: List<Event>) {
        prefs.edit().putString(KEY, EventsJson.toJson(events)).apply()
    }

    private companion object {
        const val KEY = "events_json"
    }
}
