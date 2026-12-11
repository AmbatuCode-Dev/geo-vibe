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
