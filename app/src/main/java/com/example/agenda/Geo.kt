package com.example.agenda

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale

data class LatLng(val lat: Double, val lon: Double)

enum class TransportMode(val pathPrefix: String) {
    Car("routed-car"),
    Bike("routed-bike"),
    Foot("routed-foot"),
}

data class Route(
    val points: List<LatLng>,
    val distanceMeters: Double,
    val durationSeconds: Double,
)


interface CityCache {
    fun get(city: String): LatLng?
    fun put(city: String, location: LatLng)
}

object Osm {
    private const val ROUTING_BASE = "https://routing.openstreetmap.de"
    private const val NOMINATIM_BASE = "https://nominatim.openstreetmap.org"

    fun routeUrl(start: LatLng, end: LatLng, mode: TransportMode): String =
        "$ROUTING_BASE/${mode.pathPrefix}/route/v1/driving/" +
            "${coord(start.lon)},${coord(start.lat)};${coord(end.lon)},${coord(end.lat)}" +
            "?overview=full&geometries=geojson"

    fun geocodeUrl(place: String): String =
        "$NOMINATIM_BASE/search?format=json&limit=1&q=" + URLEncoder.encode(place, "UTF-8")

    fun parseRoute(json: String): Route? = try {
        val root = JSONObject(json)
        if (root.optString("code") != "Ok") {
            null
        } else {
            val route = root.getJSONArray("routes").getJSONObject(0)
            val coordinates = route.getJSONObject("geometry").getJSONArray("coordinates")
            // GeoJSON order is [longitude, latitude].
            val points = List(coordinates.length()) { i ->
                val pair = coordinates.getJSONArray(i)
                LatLng(lat = pair.getDouble(1), lon = pair.getDouble(0))
            }
            if (points.size < 2) {
                null
            } else {
                Route(points, route.getDouble("distance"), route.getDouble("duration"))
            }
        }
    } catch (e: JSONException) {
        null
    }

    fun parseGeocode(json: String): LatLng? = try {
        val results = JSONArray(json)
        if (results.length() == 0) {
            null
        } else {
            val first = results.getJSONObject(0)
            LatLng(lat = first.getDouble("lat"), lon = first.getDouble("lon"))
        }
    } catch (e: JSONException) {
        null
    }
    private fun coord(value: Double): String = String.format(Locale.US, "%.6f", value)
}
