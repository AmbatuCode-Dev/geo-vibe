package io.github.ambatucodedev.betah.ui.search

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.core.app.ActivityCompat
import io.github.ambatucodedev.betah.location.LOCATION_PERMISSIONS

/**
 * Returns the action that shows Android's location permission dialog.
 *
 * @param onAnswer Called once the user answered, with whether Android would still show the dialog
 * after a refusal. Not called when the dialog was cut off, for example by another request.
 */
@Composable
internal fun rememberLocationRequest(onAnswer: (canAskAgain: Boolean) -> Unit): () -> Unit {
    val activity = LocalActivity.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { answers ->
        if (answers.isNotEmpty()) {
            onAnswer(
                activity != null && LOCATION_PERMISSIONS.any {
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
                }
            )
        }
    }
    return { launcher.launch(LOCATION_PERMISSIONS) }
}

/** Betah's page in the phone's settings, where a refused permission can be turned on again. */
internal fun openAppSettings(context: Context) {
    val page = Uri.fromParts("package", context.packageName, null)
    try {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, page))
    } catch (_: ActivityNotFoundException) {
        // Every phone has this page; without it there is nothing better to open.
    }
}
