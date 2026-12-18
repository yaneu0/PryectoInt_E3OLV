package com.example.agenda

import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.drawable.GradientDrawable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToInt

@Composable
fun MapScreen(
    state: MapUiState,

    upcoming: List<Pair<Event, LocalDateTime>>,
    onDirections: (Event) -> Unit,
    onTap: (LatLng) -> Unit,
    onModeSelected: (TransportMode) -> Unit,
    onClear: () -> Unit,
    onAddEvent: () -> Unit,
    onOpenAgenda: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        OsmMap(state = state, upcoming = upcoming, onTap = onTap, modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .systemBarsPadding()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NextUpBanner(next = upcoming.firstOrNull(), onDirections = onDirections)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                ModeRow(selected = state.planner.mode, onSelect = onModeSelected)
                ActionButtons(
                    canAdd = state.planner.end != null || state.planner.start != null,
                    onAdd = onAddEvent,
                    onAgenda = onOpenAgenda,
                )
            }
        }

        RouteCard(
            state = state,
            onClear = onClear,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .systemBarsPadding()
                .padding(12.dp),
        )
    }
}


@Composable
private fun OsmMap(
    state: MapUiState,
    upcoming: List<Pair<Event, LocalDateTime>>,
    onTap: (LatLng) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val mapView = remember { createMapView(context) }
    DisposableEffect(Unit) { onDispose { mapView.onDetach() } }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { map -> render(map, state, upcoming, onTap) },
    )
}

private fun createMapView(context: Context): MapView {
    val config = Configuration.getInstance()

    config.userAgentValue = OsmApi.USER_AGENT
    val base = File(context.cacheDir, "osmdroid")
    config.osmdroidBasePath = base
    config.osmdroidTileCache = File(base, "tiles")

    return MapView(context).apply {
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
        controller.setZoom(3.0)
        controller.setCenter(GeoPoint(20.0, 0.0))
    }
}


private class MapMemory {
    var centeredOn: LatLng? = null
    var fittedRoute: Route? = null
}

private fun render(
    map: MapView,
    state: MapUiState,
    upcoming: List<Pair<Event, LocalDateTime>>,
    onTap: (LatLng) -> Unit,
) {
    val memory = (map.tag as? MapMemory) ?: MapMemory().also { map.tag = it }

    // Encontrar ciudad
    val center = state.center
    if (center != null && memory.centeredOn != center) {
        map.controller.setZoom(13.0)
        map.controller.setCenter(GeoPoint(center.lat, center.lon))
        memory.centeredOn = center
    }

    map.overlays.clear()
    map.overlays.add(
        MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                onTap(LatLng(p.latitude, p.longitude))
                return true
            }

            override fun longPressHelper(p: GeoPoint): Boolean = false
        }),
    )

    val planner = state.planner
    val route = (planner.status as? RouteStatus.Ready)?.route
    if (route != null) {
        map.overlays.add(
            Polyline().apply {
                setPoints(route.points.map { GeoPoint(it.lat, it.lon) })
                outlinePaint.color = AndroidColor.parseColor("#2563EB")
                outlinePaint.strokeWidth = 12f
            },
        )
        if (memory.fittedRoute !== route) {
            memory.fittedRoute = route
            val box = BoundingBox.fromGeoPoints(route.points.map { GeoPoint(it.lat, it.lon) })
            if (box.latitudeSpan > 0.0 || box.longitudeSpan > 0.0) {
                val border = (64 * map.resources.displayMetrics.density).toInt()
                map.post { map.zoomToBoundingBox(box, true, border) }
            }
        }
    }


    upcoming.forEachIndexed { index, (event, _) ->
        map.overlays.add(
            dot(map, event.place, "#D8962B", sizeDp = if (index == 0) 30 else 22, label = event.title),
        )
    }
    planner.start?.let { map.overlays.add(dot(map, it, "#2E9E5B")) }
    planner.end?.let { map.overlays.add(dot(map, it, "#C91D23")) }
    map.invalidate()
}

private fun dot(
    map: MapView,
    at: LatLng,
    colorHex: String,
    sizeDp: Int = 24,
    label: String? = null,
): Marker {
    val density = map.resources.displayMetrics.density
    val icon = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(AndroidColor.parseColor(colorHex))
        setStroke((3 * density).toInt(), AndroidColor.WHITE)
        setSize((sizeDp * density).toInt(), (sizeDp * density).toInt())
    }
    return Marker(map).apply {
        position = GeoPoint(at.lat, at.lon)
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
        setIcon(icon)
        if (label != null) {
            title = label
        } else {
            // Start and end dots do nothing when tapped, instead of opening a popup.
            setOnMarkerClickListener { _, _ -> true }
        }
    }
}

// ---------- Controls ----------

@Composable
private fun ModeRow(
    selected: TransportMode,
    onSelect: (TransportMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .shadow(4.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TransportMode.values().forEach { mode ->
            val isSelected = mode == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(mode) },
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(mode.label()),
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

private fun TransportMode.label(): Int = when (this) {
    TransportMode.Car -> R.string.mode_car
    TransportMode.Bike -> R.string.mode_bike
    TransportMode.Foot -> R.string.mode_foot
}

@Composable
private fun RouteCard(state: MapUiState, onClear: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = headline(state.planner),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (state.cityNotFound) {
            Text(
                text = stringResource(R.string.city_not_found),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.map_attribution),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (state.planner.start != null) {
                TextButton(onClick = onClear) { Text(stringResource(R.string.action_clear)) }
            }
        }
    }
}

@Composable
private fun headline(planner: PlannerState): String = when (val status = planner.status) {
    is RouteStatus.Ready -> routeSummary(status.route)
    RouteStatus.Loading -> stringResource(R.string.route_loading)
    RouteStatus.Failed -> stringResource(R.string.route_failed)
    RouteStatus.Idle -> stringResource(
        if (planner.start == null) R.string.hint_pick_start else R.string.hint_pick_end,
    )
}

@Composable
private fun routeSummary(route: Route): String {
    val meters = route.distanceMeters
    val distance = if (meters < 1000) {
        stringResource(R.string.distance_m, meters.roundToInt())
    } else {
        stringResource(R.string.distance_km, meters / 1000.0)
    }
    val minutes = (route.durationSeconds / 60.0).roundToInt().coerceAtLeast(1)
    val duration = if (minutes < 60) {
        stringResource(R.string.duration_min, minutes)
    } else {
        stringResource(R.string.duration_h_min, minutes / 60, minutes % 60)
    }
    return stringResource(R.string.route_summary, distance, duration)
}

@Composable
private fun ActionButtons(
    canAdd: Boolean,
    onAdd: () -> Unit,
    onAgenda: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val addDescription = stringResource(R.string.action_add_event)
    val pill = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Adds an event at the pin on the map. Dimmed until there is a pin.
        Box(
            modifier = Modifier
                .size(48.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = if (canAdd) 1f else 0.4f))
                .clickable(enabled = canAdd, role = Role.Button, onClick = onAdd)
                .semantics { contentDescription = addDescription },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "+",
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        Box(
            modifier = Modifier
                .shadow(4.dp, pill)
                .clip(pill)
                .background(MaterialTheme.colorScheme.surface)
                .clickable(role = Role.Button, onClick = onAgenda)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Text(
                text = stringResource(R.string.action_agenda),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

/** The "Next up" card at the top of the map, with a button for directions. */
@Composable
private fun NextUpBanner(
    next: Pair<Event, LocalDateTime>?,
    onDirections: (Event) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val dateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val timeFormat = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), shape)
            .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (next == null) {
                Text(
                    text = stringResource(R.string.upcoming_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.upcoming_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            } else {
                val (event, startsAt) = next
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        R.string.agenda_when,
                        startsAt.toLocalDate().format(dateFormat),
                        event.start.format(timeFormat),
                        event.end.format(timeFormat),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (next != null) {
            TextButton(onClick = { onDirections(next.first) }) {
                Text(stringResource(R.string.action_directions))
            }
        }
    }
}
