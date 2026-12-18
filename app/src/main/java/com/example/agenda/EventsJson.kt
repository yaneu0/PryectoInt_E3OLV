package com.example.agenda

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeParseException

object EventsJson {
    fun toJson(events: List<Event>): String {
        val array = JSONArray()
        for (e in events) {
            val obj = JSONObject()
                .put("id", e.id)
                .put("title", e.title)
                .put("lat", e.place.lat)
                .put("lon", e.place.lon)
                .put("date", e.date.toString())
                .put("start", e.start.toString())
                .put("end", e.end.toString())
                .put("repeat", e.repeat.name)
                .put("type", e.type.name)
            e.category?.let { obj.put("category", it) }
            array.put(obj)
        }
        return array.toString()
    }

    fun parse(json: String): List<Event> = try {
        val array = JSONArray(json)
        (0 until array.length()).mapNotNull { i -> parseOne(array.optJSONObject(i)) }
    } catch (e: JSONException) {
        emptyList()
    }

    private fun parseOne(o: JSONObject?): Event? = try {
        if (o == null) {
            null
        } else {
            Event(
                id = o.getLong("id"),
                title = o.getString("title"),
                place = LatLng(lat = o.getDouble("lat"), lon = o.getDouble("lon")),
                date = LocalDate.parse(o.getString("date")),
                start = LocalTime.parse(o.getString("start")),
                end = LocalTime.parse(o.getString("end")),
                repeat = Repeat.valueOf(o.getString("repeat")),
                // Events saved before types and categories existed simply don't have these.
                type = PlaceType.values().firstOrNull { it.name == o.optString("type") } ?: PlaceType.Event,
                category = o.optString("category", "").trim().ifEmpty { null },
            )
        }
    } catch (e: JSONException) {
        null
    } catch (e: DateTimeParseException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }
}
