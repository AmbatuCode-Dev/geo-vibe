package io.github.ambatucodedev.betah

import io.github.ambatucodedev.betah.core.model.SearchPlaces
import io.github.ambatucodedev.betah.core.testing.FakeSearchPlaces

/** Creates and holds the app's dependencies. ViewModels receive them through their constructors. */
class AppContainer {
    val searchPlaces: SearchPlaces = FakeSearchPlaces()
}
