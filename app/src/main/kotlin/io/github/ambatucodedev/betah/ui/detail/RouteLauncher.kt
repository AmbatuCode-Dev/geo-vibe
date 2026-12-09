package io.github.ambatucodedev.betah.ui.detail

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import io.github.ambatucodedev.betah.core.model.PlaceResult

/**
 * Opens the route in the Maps app, or in a browser when Maps is missing (PRD 6). Returns `false`
 * when nothing could open it, so the screen can say so.
 */
fun openRoute(context: Context, place: PlaceResult): Boolean =
    mapsUris(place.location, place.name).any { uri ->
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
