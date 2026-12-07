package io.github.ambatucodedev.betah

import android.app.Application
import io.github.ambatucodedev.betah.core.data.DeviceData
import io.github.ambatucodedev.betah.core.data.bundle.AssetBundleReader
import io.github.ambatucodedev.betah.core.testing.KeywordAspectClassifier

class BetahApplication : Application() {
    val container: AppContainer by lazy {
        val deviceData = DeviceData(this)
        // Temporary: a keyword stand-in until the LiteRT classifier lands in core:ml. See
        // docs/adr/0001.
        val aspectClassifier = KeywordAspectClassifier()
        AppContainer(
            bundleReader = AssetBundleReader(assets),
            aspectClassifier = aspectClassifier,
            weatherSource = deviceData.weatherSource,
            userReviews = deviceData.userReviews(aspectClassifier)
        )
    }
}
