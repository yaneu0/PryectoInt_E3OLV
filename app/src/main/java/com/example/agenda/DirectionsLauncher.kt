package com.example.agenda

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch


@Composable
fun rememberDirections(onReady: (from: LatLng, to: LatLng) -> Unit): (LatLng) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnReady by rememberUpdatedState(onReady)
    var pending by remember { mutableStateOf<LatLng?>(null) }

    fun locateThenGo(to: LatLng) {
        scope.launch {
            val here = MyLocation.current(context)
            if (here == null) {
                Toast.makeText(context, R.string.location_unavailable, Toast.LENGTH_LONG).show()
            } else {
                currentOnReady(here, to)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val to = pending
        pending = null
        if (to != null) {
            if (grants.values.any { it }) {
                locateThenGo(to)
            } else {
                Toast.makeText(context, R.string.location_denied, Toast.LENGTH_LONG).show()
            }
        }
    }

    return { to ->
        if (MyLocation.hasPermission(context)) {
            locateThenGo(to)
        } else {
            pending = to
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }
}
