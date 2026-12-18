package com.example.agenda

data class UserProfile(val name: String, val city: String)


interface ProfileStore {
    fun load(): UserProfile?
    fun save(profile: UserProfile)
}

enum class FieldError { Empty, TooLong }

object ProfileRules {
    const val MAX_NAME = 50
    const val MAX_CITY = 80


    fun clean(raw: String): String = raw.trim().replace(Regex("\\s+"), " ")

    fun nameError(raw: String): FieldError? = check(clean(raw), MAX_NAME)

    fun cityError(raw: String): FieldError? = check(clean(raw), MAX_CITY)

    private fun check(cleaned: String, max: Int): FieldError? = when {
        cleaned.isEmpty() -> FieldError.Empty
        cleaned.length > max -> FieldError.TooLong
        else -> null
    }
}


class ProfileSetup(private val store: ProfileStore) {
    var name: String = ""
        private set
    var city: String = ""
        private set
    var nameError: FieldError? = null
        private set
    var cityError: FieldError? = null
        private set

    var profile: UserProfile? = store.load()
        private set

    fun onNameChange(value: String) {
        name = value
        nameError = null
    }

    fun onCityChange(value: String) {
        city = value
        cityError = null
    }

    fun submit(): Boolean {
        nameError = ProfileRules.nameError(name)
        cityError = ProfileRules.cityError(city)
        if (nameError != null || cityError != null) return false

        val saved = UserProfile(ProfileRules.clean(name), ProfileRules.clean(city))
        store.save(saved)
        profile = saved
        return true
    }
}
