package com.example.agenda

import android.content.Context

class SharedPrefsProfileStore(context: Context) : ProfileStore {
    private val prefs = context.applicationContext
        .getSharedPreferences("profile", Context.MODE_PRIVATE)

    override fun load(): UserProfile? {
        val name = prefs.getString(KEY_NAME, null)?.takeIf { it.isNotBlank() } ?: return null
        val city = prefs.getString(KEY_CITY, null)?.takeIf { it.isNotBlank() } ?: return null
        return UserProfile(name, city)
    }

    override fun save(profile: UserProfile) {
        prefs.edit()
            .putString(KEY_NAME, profile.name)
            .putString(KEY_CITY, profile.city)
            .apply()
    }

    private companion object {
        const val KEY_NAME = "name"
        const val KEY_CITY = "city"
    }
}
