package io.github.ambatucodedev.betah

import io.github.ambatucodedev.betah.core.data.BundleAreaSource
import io.github.ambatucodedev.betah.core.data.bundle.BundleReader
import io.github.ambatucodedev.betah.core.data.bundle.CatalogRepository
import io.github.ambatucodedev.betah.core.data.risk.RuleRiskPredictor
import io.github.ambatucodedev.betah.core.data.search.BundleGetPlaceDetail
import io.github.ambatucodedev.betah.core.data.search.BundleSearchPlaces
import io.github.ambatucodedev.betah.core.data.weather.UnavailableWeatherSource
import io.github.ambatucodedev.betah.core.model.AreaSource
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectClassifier
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.GetPlaceDetail
import io.github.ambatucodedev.betah.core.model.ModelUnavailableException
import io.github.ambatucodedev.betah.core.model.RiskPredictor
import io.github.ambatucodedev.betah.core.model.SearchPlaces
import io.github.ambatucodedev.betah.core.model.WeatherSource
import io.github.ambatucodedev.betah.core.testing.KeywordAspectClassifier
import io.github.ambatucodedev.betah.ui.simulation.SimulationStore

/** Creates and holds the app's dependencies. ViewModels receive them through their constructors. */
class AppContainer(bundleReader: BundleReader, allowStandInClassifier: Boolean = true) {
    val catalogRepository = CatalogRepository(bundleReader)

    // Temporary: a keyword stand-in until the LiteRT classifier lands in core:ml. See docs/adr/0001.
    private val aspectClassifier: AspectClassifier = if (allowStandInClassifier) {
        KeywordAspectClassifier()
    } else {
        object : AspectClassifier {
            override val modelVersion: String = "unavailable"

            override suspend fun predict(text: String): Map<Aspect, AspectPrediction> =
                throw ModelUnavailableException("Aspect classifier model is not bundled")
        }
    }

    // MVP: weather comes from Simulation only, and risk from the rules (PRD 7).
    private val weatherSource: WeatherSource = UnavailableWeatherSource()
    private val riskPredictor: RiskPredictor = RuleRiskPredictor()

    val searchPlaces: SearchPlaces =
        BundleSearchPlaces(catalogRepository, aspectClassifier, weatherSource, riskPredictor)

    val getPlaceDetail: GetPlaceDetail =
        BundleGetPlaceDetail(catalogRepository, aspectClassifier, weatherSource, riskPredictor)

    val areaSource: AreaSource = BundleAreaSource(catalogRepository)

    val simulationStore = SimulationStore()
}
