package io.github.ambatucodedev.betah

import android.app.Application
import android.content.pm.ApplicationInfo
import io.github.ambatucodedev.betah.core.data.DeviceData
import io.github.ambatucodedev.betah.core.data.bundle.AssetBundleReader
import io.github.ambatucodedev.betah.core.model.Aspect
import io.github.ambatucodedev.betah.core.model.AspectClassifier
import io.github.ambatucodedev.betah.core.model.AspectPrediction
import io.github.ambatucodedev.betah.core.model.ModelUnavailableException
import io.github.ambatucodedev.betah.core.testing.KeywordAspectClassifier

class BetahApplication : Application() {
    val container: AppContainer by lazy {
        val deviceData = DeviceData(this)
        val isDebuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        // Temporary: a keyword stand-in until the LiteRT classifier lands in core:ml. See
        // docs/adr/0001.
        val aspectClassifier: AspectClassifier = if (isDebuggable) {
            KeywordAspectClassifier()
        } else {
            object : AspectClassifier {
                override val modelVersion: String = "unavailable"

                override suspend fun predict(text: String): Map<Aspect, AspectPrediction> =
                    throw ModelUnavailableException("Aspect classifier model is not bundled")
            }
        }
        AppContainer(
            bundleReader = AssetBundleReader(assets),
            aspectClassifier = aspectClassifier,
            weatherSource = deviceData.weatherSource,
            userReviews = deviceData.userReviews(aspectClassifier)
        )
    }
}
