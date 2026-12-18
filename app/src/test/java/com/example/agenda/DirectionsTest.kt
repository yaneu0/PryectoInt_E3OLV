package com.example.agenda

import org.junit.Assert.assertEquals
import org.junit.Test

class DirectionsTest {
    private val here = LatLng(1.0, 1.0)
    private val there = LatLng(2.0, 2.0)
    private val route = Route(listOf(here, there), distanceMeters = 100.0, durationSeconds = 60.0)

    @Test fun setsBothPointsAndStartsLoading() {
        val s = Planner.directions(PlannerState(), here, there)
        assertEquals(here, s.start)
        assertEquals(there, s.end)
        assertEquals(RouteStatus.Loading, s.status)
    }

    @Test fun keepsTheChosenMode() =
        assertEquals(TransportMode.Foot, Planner.directions(PlannerState(mode = TransportMode.Foot), here, there).mode)

    @Test fun replacesAnExistingRoute() {
        val old = Planner.routeLoaded(
            Planner.tap(Planner.tap(PlannerState(), LatLng(5.0, 5.0)), LatLng(6.0, 6.0)),
            route,
        )
        val s = Planner.directions(old, here, there)
        assertEquals(RouteStatus.Loading, s.status)
        assertEquals(there, s.end)
    }

    @Test fun theRouteCanBeStoredAfterwards() = assertEquals(
        RouteStatus.Ready(route),
        Planner.routeLoaded(Planner.directions(PlannerState(), here, there), route).status,
    )
}
