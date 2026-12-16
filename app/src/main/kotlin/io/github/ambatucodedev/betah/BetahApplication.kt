package io.github.ambatucodedev.betah

import android.app.Application
import io.github.ambatucodedev.betah.core.data.DeviceData
import io.github.ambatucodedev.betah.core.data.bundle.AssetBundleReader
import io.github.ambatucodedev.betah.core.ml.LiteRtAspectClassifier
import io.github.ambatucodedev.betah.core.ml.LiteRtRiskPredictor
import io.github.ambatucodedev.betah.location.AndroidLocationSource

class BetahApplication : Application() {
    val container: AppContainer by lazy {
        val deviceData = DeviceData(this)
        // Model 1 on LiteRT (PRD 9). It loads on first use; a failed load surfaces as
        // ModelUnavailableException, so search falls back to the aspect buttons.
        val aspectClassifier = LiteRtAspectClassifier(assets)
        AppContainer(
            bundleReader = AssetBundleReader(assets),
            aspectClassifier = aspectClassifier,
            weatherSource = deviceData.weatherSource,
            userReviews = deviceData.userReviews(aspectClassifier),
            locationSource = AndroidLocationSource(this),
            // Model 2 on LiteRT (PRD 10). If it fails, the search uses the MVP rules (P1-6).
            riskPredictor = LiteRtRiskPredictor(assets)
        )
    }
}
