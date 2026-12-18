package com.example.agenda

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class OsmApi {
    suspend fun geocodeCity(city: String): LatLng? =
        get(Osm.geocodeUrl(city))?.let { Osm.parseGeocode(it) }

    suspend fun route(start: LatLng, end: LatLng, mode: TransportMode): Route? =
        get(Osm.routeUrl(start, end, mode))?.let { Osm.parseRoute(it) }

    private suspend fun get(url: String): String? = withContext(Dispatchers.IO) {
        try {
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 10_000
                connection.readTimeout = 15_000
                // OpenStreetMap's servers require a User-Agent that identifies the app.
                connection.setRequestProperty("User-Agent", USER_AGENT)
                connection.setRequestProperty("Accept", "application/json")
                if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                    connection.inputStream.bufferedReader().use { it.readText() }
                } else {
                    null
                }
            } finally {
                connection.disconnect()
            }
        } catch (e: IOException) {
            null
        }
    }

    companion object {
        const val USER_AGENT = "AgendaApp/1.0 (Android)"
    }
}
