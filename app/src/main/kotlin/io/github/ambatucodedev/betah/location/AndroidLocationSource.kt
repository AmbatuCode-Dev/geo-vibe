package io.github.ambatucodedev.betah.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import io.github.ambatucodedev.betah.core.model.GeoPoint
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/** Reads the position from [LocationManager], so it needs no Play services. */
class AndroidLocationSource(private val context: Context) : DeviceLocationSource {

    private val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    override fun isAllowed(): Boolean = LOCATION_PERMISSIONS.any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    /** Asks every switched-on provider. `null` at once when the phone's location is off. */
    override suspend fun current(): GeoPoint? {
        if (!isAllowed()) return null
        val attempts = providers()
            .filter { manager.isProviderEnabled(it) }
            .map<String, suspend () -> GeoPoint?> { provider -> { currentFrom(provider) } }
        return firstFound(attempts)
    }

    override suspend fun lastKnown(): GeoPoint? {
        if (!isAllowed()) return null
        return providers()
            .mapNotNull(::lastKnownFrom)
            .maxByOrNull { it.elapsedRealtimeNanos }
            ?.toGeoPoint()
    }

    private fun providers(): List<String> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
        add(LocationManager.NETWORK_PROVIDER)
        add(LocationManager.GPS_PROVIDER)
    }.filter { LocationManagerCompat.hasProvider(manager, it) }

    @SuppressLint("MissingPermission") // Checked in current(); firstFound handles a refusal.
    private suspend fun currentFrom(provider: String): GeoPoint? =
        suspendCancellableCoroutine { continuation ->
            val cancel = CancellationSignal()
            continuation.invokeOnCancellation { cancel.cancel() }
            LocationManagerCompat.getCurrentLocation(
                manager,
                provider,
                cancel,
                ContextCompat.getMainExecutor(context)
            ) { location: Location? ->
                if (continuation.isActive) continuation.resume(location?.toGeoPoint())
            }
        }

    private fun lastKnownFrom(provider: String): Location? = try {
        manager.getLastKnownLocation(provider)
    } catch (_: SecurityException) {
        // The GPS provider with only the approximate permission, on Android 11 and older.
        null
    }
}

/** Asked for together, so Android lets the user choose precise or approximate. */
internal val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

private fun Location.toGeoPoint() = GeoPoint(latitude, longitude)
