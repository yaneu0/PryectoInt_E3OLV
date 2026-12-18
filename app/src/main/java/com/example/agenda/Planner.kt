package com.example.agenda

sealed interface RouteStatus {
    data object Idle : RouteStatus
    data object Loading : RouteStatus
    data class Ready(val route: Route) : RouteStatus
    data object Failed : RouteStatus
}

data class PlannerState(
    val start: LatLng? = null,
    val end: LatLng? = null,
    val mode: TransportMode = TransportMode.Car,
    val status: RouteStatus = RouteStatus.Idle,
)

object Planner {

    fun tap(s: PlannerState, point: LatLng): PlannerState = when {
        s.start == null -> s.copy(start = point, end = null, status = RouteStatus.Idle)
        s.end == null -> s.copy(end = point, status = RouteStatus.Loading)
        else -> s.copy(start = point, end = null, status = RouteStatus.Idle)
    }

    fun setMode(s: PlannerState, mode: TransportMode): PlannerState = when {
        mode == s.mode -> s
        s.start != null && s.end != null -> s.copy(mode = mode, status = RouteStatus.Loading)
        else -> s.copy(mode = mode)
    }

    fun clear(s: PlannerState): PlannerState = PlannerState(mode = s.mode)

    fun directions(s: PlannerState, from: LatLng, to: LatLng): PlannerState =
        s.copy(start = from, end = to, status = RouteStatus.Loading)

    // Results are only accepted while we are still waiting for one, so a slow
    // answer can't overwrite a map the user has already cleared.
    fun routeLoaded(s: PlannerState, route: Route): PlannerState =
        if (s.status == RouteStatus.Loading) s.copy(status = RouteStatus.Ready(route)) else s

    fun routeFailed(s: PlannerState): PlannerState =
        if (s.status == RouteStatus.Loading) s.copy(status = RouteStatus.Failed) else s
}
