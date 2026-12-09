package io.github.ambatucodedev.betah.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object CariRoute

@Serializable
data object HasilRoute

/** Placeholder until the Detail screen lands in the next PR. */
@Serializable
data class DetailRoute(val placeId: String)
