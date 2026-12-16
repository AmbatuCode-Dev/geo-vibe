package io.github.ambatucodedev.betah.ui.format

import io.github.ambatucodedev.betah.ui.search.GpsFailure
import io.github.ambatucodedev.betah.ui.search.GpsState

// Copy for searching from the phone's position (Figma 265:1332, 265:1429, 265:1579).

/** The search location on the Cari card. After a failure it is the area again. */
fun locationName(gps: GpsState, areaName: String?): String? = when (gps) {
    GpsState.Locating -> "Nyari lokasimu…"
    is GpsState.Found -> if (gps.isLastKnown) "Lokasi terakhirmu" else "Lokasimu sekarang"
    GpsState.Off, is GpsState.Failed -> areaName
}

/** @property opensSettings Only the phone's settings can help; otherwise trying again can. */
data class LocationMessage(val text: String, val opensSettings: Boolean = false)

/** What went wrong with the position, or `null` when nothing did. */
fun locationMessage(gps: GpsState, areaName: String): LocationMessage? = when (gps) {
    GpsState.Off, GpsState.Locating -> null

    is GpsState.Found -> if (gps.isLastKnown) {
        LocationMessage(
            "Posisimu sekarang belum ketemu. Betah pakai lokasi terakhir yang disimpan HP."
        )
    } else {
        null
    }

    is GpsState.Failed -> when (gps.reason) {
        GpsFailure.NOT_FOUND -> LocationMessage(
            "Lokasimu nggak ketemu, jadi Betah tetap pakai $areaName. Cek GPS HP-mu, ya."
        )

        GpsFailure.DENIED -> LocationMessage(
            "Izin lokasi ditolak, jadi Betah tetap pakai $areaName."
        )

        GpsFailure.DENIED_FOR_GOOD -> LocationMessage(
            "Izin lokasi dimatikan. Nyalakan di pengaturan kalau mau pakai lokasimu.",
            opensSettings = true
        )
    }
}

/** Body of the empty state when the user searched from somewhere without any places. */
fun nothingNearbyBody(areaNames: List<String>): String {
    val names = if (areaNames.size <= 2) {
        areaNames.joinToString(" dan ")
    } else {
        areaNames.dropLast(1).joinToString(", ") + ", dan " + areaNames.last()
    }
    return "Data Betah baru ada di $names. Coba pindah ke salah satunya dulu, ya."
}
