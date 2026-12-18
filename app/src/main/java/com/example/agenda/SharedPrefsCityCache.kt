package com.example.agenda

import android.content.Context

class SharedPrefsCityCache(context: Context) : CityCache {
    private val prefs = context.applicationContext
        .getSharedPreferences("city_location", Context.MODE_PRIVATE)

    override fun get(city: String): LatLng? {
        if (prefs.getString(KEY_CITY, null) != city) return null
        val lat = prefs.getString(KEY_LAT, null)?.toDoubleOrNull() ?: return null
        val lon = prefs.getString(KEY_LON, null)?.toDoubleOrNull() ?: return null
        return LatLng(lat, lon)
    }

    override fun put(city: String, location: LatLng) {
        prefs.edit()
            .putString(KEY_CITY, city)
            .putString(KEY_LAT, location.lat.toString())
            .putString(KEY_LON, location.lon.toString())
            .apply()
    }

    private companion object {
        const val KEY_CITY = "city"
        const val KEY_LAT = "lat"
        const val KEY_LON = "lon"
    }
}
