package com.example.agenda

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import java.time.LocalDateTime

private enum class Screen { Map, NewEvent, Agenda }

class MainActivity : ComponentActivity() {
    private val setupViewModel: SetupViewModel by viewModels {
        SetupViewModelFactory(SharedPrefsProfileStore(applicationContext))
    }
    private val mapViewModel: MapViewModel by viewModels {
        MapViewModelFactory(
            city = SharedPrefsProfileStore(applicationContext).load()?.city.orEmpty(),
            cityCache = SharedPrefsCityCache(applicationContext),
        )
    }

    private val eventsViewModel: EventsViewModel by viewModels {
        EventsViewModelFactory(SharedPrefsEventStore(applicationContext))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lightBars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = lightBars, navigationBarStyle = lightBars)

        setContent {
            AgendaTheme {
                val setup = setupViewModel.state
                var screen by rememberSaveable { mutableStateOf(Screen.Map) }

                val startDirections = rememberDirections { from, to ->
                    mapViewModel.showDirections(from, to)
                    screen = Screen.Map
                }

                if (setup.profile == null) {
                    OnboardingScreen(
                        state = setup,
                        onNameChange = setupViewModel::onNameChange,
                        onCityChange = setupViewModel::onCityChange,
                        onSubmit = setupViewModel::submit,
                    )
                } else {
                    val map = mapViewModel.state
                    when (screen) {
                        Screen.Map -> {
                            val events = eventsViewModel.events
                            val upcoming = remember(events) { Agenda.upcoming(events, LocalDateTime.now()) }
                            MapScreen(
                                state = map,
                                upcoming = upcoming,
                                onDirections = { event -> startDirections(event.place) },
                                onTap = mapViewModel::onMapTap,
                                onModeSelected = mapViewModel::onModeSelected,
                                onClear = mapViewModel::onClear,
                                onAddEvent = { screen = Screen.NewEvent },
                                onOpenAgenda = { screen = Screen.Agenda },
                            )
                        }

                        Screen.NewEvent -> {
                            val place = map.planner.end ?: map.planner.start
                            if (place == null) {
                                LaunchedEffect(Unit) { screen = Screen.Map }
                            } else {
                                NewEventScreen(
                                    place = place,
                                    categories = Categories.from(eventsViewModel.events),
                                    onSave = { event ->
                                        eventsViewModel.add(event)
                                        screen = Screen.Agenda
                                    },
                                    onCancel = { screen = Screen.Map },
                                )
                            }
                        }

                        Screen.Agenda -> AgendaScreen(
                            events = eventsViewModel.events,
                            onDelete = eventsViewModel::remove,
                            onDirections = { event -> startDirections(event.place) },
                            onBack = { screen = Screen.Map },
                        )
                    }
                }
            }
        }
    }
}
