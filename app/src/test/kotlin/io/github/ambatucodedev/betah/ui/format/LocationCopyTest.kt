package io.github.ambatucodedev.betah.ui.format

import io.github.ambatucodedev.betah.core.model.GeoPoint
import io.github.ambatucodedev.betah.ui.search.GpsFailure
import io.github.ambatucodedev.betah.ui.search.GpsState
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocationCopyTest {

    private val found = GpsState.Found(GeoPoint(-6.2, 106.85), Instant.EPOCH)
    private val lastKnown = found.copy(isLastKnown = true)

    @Test
    fun names() {
        assertEquals("Tebet", locationName(GpsState.Off, "Tebet"))
        assertEquals("Nyari lokasimu…", locationName(GpsState.Locating, "Tebet"))
        assertEquals("Lokasimu sekarang", locationName(found, "Tebet"))
        assertEquals("Lokasi terakhirmu", locationName(lastKnown, "Tebet"))
        GpsFailure.entries.forEach {
            assertEquals("Tebet", locationName(GpsState.Failed(it), "Tebet"))
        }
    }

    @Test
    fun noMessageWhenNothingWentWrong() {
        assertNull(locationMessage(GpsState.Off, "Tebet"))
        assertNull(locationMessage(GpsState.Locating, "Tebet"))
        assertNull(locationMessage(found, "Tebet"))
    }

    @Test
    fun messages() {
        assertEquals(
            LocationMessage(
                "Posisimu sekarang belum ketemu. Betah pakai lokasi terakhir yang disimpan HP."
            ),
            locationMessage(lastKnown, "Tebet")
        )
        assertEquals(
            LocationMessage(
                "Lokasimu nggak ketemu, jadi Betah tetap pakai Rawamangun. Cek GPS HP-mu, ya."
            ),
            locationMessage(GpsState.Failed(GpsFailure.NOT_FOUND), "Rawamangun")
        )
        assertEquals(
            LocationMessage("Izin lokasi ditolak, jadi Betah tetap pakai Tebet."),
            locationMessage(GpsState.Failed(GpsFailure.DENIED), "Tebet")
        )
        assertEquals(
            LocationMessage(
                "Izin lokasi dimatikan. Nyalakan di pengaturan kalau mau pakai lokasimu.",
                opensSettings = true
            ),
            locationMessage(GpsState.Failed(GpsFailure.DENIED_FOR_GOOD), "Tebet")
        )
    }

    @Test
    fun nothingNearbyNamesEveryArea() {
        assertEquals(
            "Data Betah baru ada di Tebet dan Rawamangun. Coba pindah ke salah satunya dulu, ya.",
            nothingNearbyBody(listOf("Tebet", "Rawamangun"))
        )
        assertEquals(
            "Data Betah baru ada di Tebet, Rawamangun, dan Kemang. Coba pindah ke salah " +
                "satunya dulu, ya.",
            nothingNearbyBody(listOf("Tebet", "Rawamangun", "Kemang"))
        )
    }
}
