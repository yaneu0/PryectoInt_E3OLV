package com.example.agenda

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

data class SetupState(
    val name: String,
    val city: String,
    val nameError: FieldError?,
    val cityError: FieldError?,
    val profile: UserProfile?,
)

class SetupViewModel(store: ProfileStore) : ViewModel() {
    private val setup = ProfileSetup(store)

    var state by mutableStateOf(snapshot())
        private set

    fun onNameChange(value: String) {
        setup.onNameChange(value)
        state = snapshot()
    }

    fun onCityChange(value: String) {
        setup.onCityChange(value)
        state = snapshot()
    }

    fun submit() {
        setup.submit()
        state = snapshot()
    }

    private fun snapshot() = SetupState(
        name = setup.name,
        city = setup.city,
        nameError = setup.nameError,
        cityError = setup.cityError,
        profile = setup.profile,
    )
}

class SetupViewModelFactory(private val store: ProfileStore) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = SetupViewModel(store) as T
}
