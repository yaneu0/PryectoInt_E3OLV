package com.example.agenda

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlannerTest {
    private val a = LatLng(1.0, 1.0)
    private val b = LatLng(2.0, 2.0)
    private val c = LatLng(3.0, 3.0)
    private val route = Route(listOf(a, b), distanceMeters = 100.0, durationSeconds = 60.0)

    @Test fun firstTapSetsStart() {
        val s = Planner.tap(PlannerState(), a)
        assertEquals(a, s.start)
        assertNull(s.end)
        assertEquals(RouteStatus.Idle, s.status)
    }

    @Test fun secondTapSetsDestinationAndStartsLoading() {
        val s = Planner.tap(Planner.tap(PlannerState(), a), b)
        assertEquals(a, s.start)
        assertEquals(b, s.end)
        assertEquals(RouteStatus.Loading, s.status)
    }

    @Test fun thirdTapStartsOver() {
        val s = Planner.tap(Planner.tap(Planner.tap(PlannerState(), a), b), c)
        assertEquals(c, s.start)
        assertNull(s.end)
        assertEquals(RouteStatus.Idle, s.status)
    }

    @Test fun routeIsStoredWhileLoading() {
        val loading = Planner.tap(Planner.tap(PlannerState(), a), b)
        assertEquals(RouteStatus.Ready(route), Planner.routeLoaded(loading, route).status)
    }

    @Test fun lateRouteIsIgnoredAfterClear() {
        val loading = Planner.tap(Planner.tap(PlannerState(), a), b)
        val cleared = Planner.clear(loading)
        assertEquals(cleared, Planner.routeLoaded(cleared, route))
        assertEquals(cleared, Planner.routeFailed(cleared))
    }

    @Test fun failureIsRecordedWhileLoading() {
        val loading = Planner.tap(Planner.tap(PlannerState(), a), b)
        assertEquals(RouteStatus.Failed, Planner.routeFailed(loading).status)
    }

    @Test fun changingModeWithBothPointsReloads() {
        val ready = Planner.routeLoaded(Planner.tap(Planner.tap(PlannerState(), a), b), route)
        val s = Planner.setMode(ready, TransportMode.Foot)
        assertEquals(TransportMode.Foot, s.mode)
        assertEquals(RouteStatus.Loading, s.status)
    }

    @Test fun changingModeWithOnePointStaysIdle() {
        val s = Planner.setMode(Planner.tap(PlannerState(), a), TransportMode.Bike)
        assertEquals(TransportMode.Bike, s.mode)
        assertEquals(RouteStatus.Idle, s.status)
    }

    @Test fun pickingTheSameModeChangesNothing() {
        val ready = Planner.routeLoaded(Planner.tap(Planner.tap(PlannerState(), a), b), route)
        assertEquals(ready, Planner.setMode(ready, TransportMode.Car))
    }

    @Test fun clearKeepsTheChosenMode() {
        val s = Planner.clear(Planner.setMode(Planner.tap(PlannerState(), a), TransportMode.Foot))
        assertEquals(PlannerState(mode = TransportMode.Foot), s)
    }
}
