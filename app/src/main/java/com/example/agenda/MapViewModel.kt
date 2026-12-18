package com.example.agenda

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class MapUiState(
    val planner: PlannerState = PlannerState(),
    /** Where to center the map. Null until the user's city has been found. */
    val center: LatLng? = null,
    val cityNotFound: Boolean = false,
)

class MapViewModel(
    private val api: OsmApi,
    private val cityCache: CityCache,
    private val city: String,
) : ViewModel() {

    var state by mutableStateOf(MapUiState())
        private set

    private var routeJob: Job? = null

    init {
        locateCity()
    }

    fun onMapTap(point: LatLng) = update(Planner.tap(state.planner, point))

    fun onModeSelected(mode: TransportMode) = update(Planner.setMode(state.planner, mode))

    fun onClear() = update(Planner.clear(state.planner))

    fun showDirections(from: LatLng, to: LatLng) = update(Planner.directions(state.planner, from, to))

    private fun update(next: PlannerState) {
        routeJob?.cancel()
        state = state.copy(planner = next)
        if (next.status == RouteStatus.Loading) requestRoute(next)
    }

    private fun requestRoute(planner: PlannerState) {
        val start = planner.start ?: return
        val end = planner.end ?: return
        routeJob = viewModelScope.launch {
            // Small pause so quick taps don't spam the free routing server
            // (its limit is about one request per second).
            delay(300)
            val route = api.route(start, end, planner.mode)
            val current = state.planner
            state = state.copy(
                planner = if (route != null) {
                    Planner.routeLoaded(current, route)
                } else {
                    Planner.routeFailed(current)
                },
            )
        }
    }

    private fun locateCity() {
        val cached = cityCache.get(city)
        if (cached != null) {
            state = state.copy(center = cached)
            return
        }
        viewModelScope.launch {
            val found = api.geocodeCity(city)
            if (found != null) {
                cityCache.put(city, found)
                state = state.copy(center = found)
            } else {
                state = state.copy(cityNotFound = true)
            }
        }
    }
}

class MapViewModelFactory(
    private val city: String,
    private val cityCache: CityCache,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        MapViewModel(OsmApi(), cityCache, city) as T
}
