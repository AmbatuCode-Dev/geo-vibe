package io.github.ambatucodedev.betah

import io.github.ambatucodedev.betah.core.data.BundleAreaSource
import io.github.ambatucodedev.betah.core.data.bundle.BundleReader
import io.github.ambatucodedev.betah.core.data.bundle.CatalogRepository
import io.github.ambatucodedev.betah.core.data.risk.RuleRiskPredictor
import io.github.ambatucodedev.betah.core.data.search.BundleGetPlaceDetail
import io.github.ambatucodedev.betah.core.data.search.BundleSearchPlaces
import io.github.ambatucodedev.betah.core.model.AreaSource
import io.github.ambatucodedev.betah.core.model.AspectClassifier
import io.github.ambatucodedev.betah.core.model.GetPlaceDetail
import io.github.ambatucodedev.betah.core.model.RiskPredictor
import io.github.ambatucodedev.betah.core.model.SearchPlaces
import io.github.ambatucodedev.betah.core.model.UserReviews
import io.github.ambatucodedev.betah.core.model.WeatherSource
import io.github.ambatucodedev.betah.location.DeviceLocationSource
import io.github.ambatucodedev.betah.ui.simulation.SimulationStore

/**
 * Creates and holds the app's dependencies. ViewModels receive them through their constructors.
 * Everything that needs Android (assets, Room, the network) comes in from [BetahApplication], so
 * tests can build the container on the JVM.
 */
class AppContainer(
    bundleReader: BundleReader,
    val aspectClassifier: AspectClassifier,
    val weatherSource: WeatherSource,
    val userReviews: UserReviews,
    val locationSource: DeviceLocationSource,
    // The app passes Model 2 (the MLP); JVM tests keep the rules. TripRisk falls back to the
    // rules whenever the model fails.
    val riskPredictor: RiskPredictor = RuleRiskPredictor()
) {
    val catalogRepository = CatalogRepository(bundleReader)

    val searchPlaces: SearchPlaces =
        BundleSearchPlaces(catalogRepository, aspectClassifier, weatherSource, riskPredictor)

    val getPlaceDetail: GetPlaceDetail = BundleGetPlaceDetail(
        catalogRepository,
        aspectClassifier,
        weatherSource,
        riskPredictor,
        userReviews
    )

    val areaSource: AreaSource = BundleAreaSource(catalogRepository)

    val simulationStore = SimulationStore()
}
