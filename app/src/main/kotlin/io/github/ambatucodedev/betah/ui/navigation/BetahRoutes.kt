package io.github.ambatucodedev.betah.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object CariRoute

@Serializable
data object HasilRoute

/** Detail of one place, rebuilt from its id after process death. */
@Serializable
data class DetailRoute(val placeId: String)

@Serializable
data object SimulasiRoute

@Serializable
data object TentangRoute

/** Full text of one bundled license; [licenseId] is an `AppLicense` name. */
@Serializable
data class LisensiRoute(val licenseId: String)

/**
 * Write or edit the user's review of one place. The name and sample flag come from Detail, so this
 * screen needs no search query.
 */
@Serializable
data class TulisUlasanRoute(val placeId: String, val placeName: String, val isSample: Boolean)
