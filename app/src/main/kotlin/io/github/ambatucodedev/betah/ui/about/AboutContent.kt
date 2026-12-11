package io.github.ambatucodedev.betah.ui.about

/** Copy for the Tentang screen (PRD 13: attribution and transparency). */
internal const val ABOUT_INTRO =
    "Betah bantu cari tempat kerja atau nongkrong dari isi ulasan, bukan cuma bintang."
internal const val ABOUT_SAMPLE =
    "Tempat berlabel Contoh itu fiktif. Ulasannya ditulis tim sebagai contoh, bukan ulasan " +
        "pengunjung asli."
internal const val ABOUT_SIMULATION =
    "Simulasi cuma untuk demo. Lokasi, jam, cuaca, dan mode offline bisa diganti; selama aktif, " +
        "semua layar diberi pita."
internal const val ABOUT_OFFLINE =
    "Pencarian dan pembacaan ulasan jalan di HP, tanpa internet dan tanpa AI dari luar."
internal const val OSM_ATTRIBUTION = "Data tempat © OpenStreetMap contributors"
internal const val OSM_LICENSE = "Lisensi ODbL"
internal const val OPEN_METEO_ATTRIBUTION = "Data cuaca dari Open-Meteo.com"
internal const val OPEN_METEO_LICENSE = "Lisensi CC BY 4.0"

/** Third-party assets bundled in the APK, with their license text under `assets/licenses`. */
enum class AppLicense(val title: String, val licenseName: String, val assetPath: String) {
    PLUS_JAKARTA_SANS("Plus Jakarta Sans", "SIL OFL 1.1", "licenses/plus_jakarta_sans_OFL.txt"),
    MATERIAL_SYMBOLS("Material Symbols", "Apache 2.0", "licenses/material_symbols_APACHE-2.0.txt");

    companion object {
        /** The license whose [name] is [id], or `null` for an id this build no longer has. */
        fun fromId(id: String): AppLicense? = entries.firstOrNull { it.name == id }
    }
}

/** "Versi 0.1.0", or `null` when the version name is unknown so the row is hidden. */
fun versionLabel(versionName: String?): String? =
    versionName?.takeIf { it.isNotBlank() }?.let { "Versi $it" }
