package com.example.agenda

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoTest {
    private val start = LatLng(lat = 19.1738, lon = -96.1342)
    private val end = LatLng(lat = 19.18, lon = -96.13)

    @Test fun routeUrlUsesModePrefixAndLonLatOrder() = assertEquals(
        "https://routing.openstreetmap.de/routed-foot/route/v1/driving/" +
            "-96.134200,19.173800;-96.130000,19.180000?overview=full&geometries=geojson",
        Osm.routeUrl(start, end, TransportMode.Foot),
    )

    @Test fun eachModeHasItsOwnServerPath() {
        assertTrue(Osm.routeUrl(start, end, TransportMode.Car).contains("/routed-car/"))
        assertTrue(Osm.routeUrl(start, end, TransportMode.Bike).contains("/routed-bike/"))
    }

    @Test fun routeUrlNeverUsesScientificNotation() {
        val url = Osm.routeUrl(LatLng(0.00001, 0.00002), end, TransportMode.Car)
        assertTrue(url.contains("0.000020,0.000010"))
    }

    @Test fun geocodeUrlEncodesThePlaceName() = assertEquals(
        "https://nominatim.openstreetmap.org/search?format=json&limit=1&q=San+Jos%C3%A9%2C+CA",
        Osm.geocodeUrl("San José, CA"),
    )

    @Test fun parsesARealisticOsrmResponse() {
        val json = """
            {"code":"Ok","routes":[{"geometry":{"type":"LineString","coordinates":
            [[-96.1342,19.1738],[-96.1330,19.1745],[-96.1300,19.1800]]},
            "legs":[],"distance":1532.4,"duration":212.7,"weight_name":"routability","weight":212.7}],
            "waypoints":[]}
        """.trimIndent()
        val route = Osm.parseRoute(json)!!
        assertEquals(3, route.points.size)
        assertEquals(LatLng(lat = 19.1738, lon = -96.1342), route.points.first())
        assertEquals(LatLng(lat = 19.18, lon = -96.13), route.points.last())
        assertEquals(1532.4, route.distanceMeters, 0.001)
        assertEquals(212.7, route.durationSeconds, 0.001)
    }

    @Test fun noRouteGivesNull() =
        assertNull(Osm.parseRoute("""{"code":"NoRoute","message":"Impossible route"}"""))

    @Test fun garbageRouteResponsesGiveNull() {
        assertNull(Osm.parseRoute(""))
        assertNull(Osm.parseRoute("<html>Bad gateway</html>"))
        assertNull(Osm.parseRoute("""{"code":"Ok","routes":[]}"""))
    }

    @Test fun parsesNominatimResult() {
        val json = """[{"place_id":1,"lat":"19.1903","lon":"-96.1533","display_name":"Veracruz, Mexico"}]"""
        assertEquals(LatLng(lat = 19.1903, lon = -96.1533), Osm.parseGeocode(json))
    }

    @Test fun unknownPlaceGivesNull() = assertNull(Osm.parseGeocode("[]"))

    @Test fun garbageGeocodeResponseGivesNull() = assertNull(Osm.parseGeocode("not json"))
}
